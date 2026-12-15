package com.mathweb.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mathweb.entity.User;
import com.mathweb.enums.Role;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.UserRepository;
import com.mathweb.service.FileStorageService;
import com.mathweb.util.TransactionCallbacks;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AccountPrivacyService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final FileStorageService files;
    private final EmailOutboxPayloadCipher mailCipher;

    public AccountPrivacyService(JdbcTemplate jdbc, ObjectMapper json, UserRepository users,
                                 PasswordEncoder passwords, FileStorageService files,
                                 EmailOutboxPayloadCipher mailCipher) {
        this.jdbc = jdbc;
        this.json = json;
        this.users = users;
        this.passwords = passwords;
        this.files = files;
        this.mailCipher = mailCipher;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Map<String, Object> exportData(long userId) {
        List<Map<String, Object>> account = jdbc.queryForList("""
                select id, first_name, last_name, email, role, email_verified, active, avatar_url,
                       age_eligibility_confirmed_at, created_at, updated_at
                from users where id = ?
                """, userId);
        if (account.isEmpty()) {
            throw new ResourceNotFoundException("User", userId);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("exportedAt", Instant.now());
        result.put("account", account.getFirst());
        result.put("comments", rows("select to_jsonb(c) from comments c where user_id = ?", userId));
        result.put("commentVotes", rows("select to_jsonb(v) from comment_votes v where user_id = ?", userId));
        result.put("problemAttempts", rows("select to_jsonb(a) from problem_attempts a where user_id = ?", userId));
        result.put("questProgress", rows("select to_jsonb(q) from user_quest_progress q where user_id = ?", userId));
        result.put("activityDays", rows("select to_jsonb(d) from user_activity_days d where user_id = ?", userId));
        result.put("notifications", rows("select to_jsonb(n) from notifications n where user_id = ?", userId));
        result.put("access", rows("select to_jsonb(s) from subscriptions s where user_id = ?", userId));
        result.put("accessGrants", rows("select to_jsonb(g) - 'granted_by' from access_grants g where user_id = ?", userId));
        result.put("payments", rows("select to_jsonb(p) from payments p where user_id = ?", userId));
        result.put("checkoutOrders", rows("""
                select to_jsonb(o) - 'checkout_url' - 'failure_reason'
                from paddle_checkout_orders o where user_id = ?
                """, userId));
        result.put("homework", rows("""
                select to_jsonb(h) - 'questions' - 'teacher_id'
                from homework_assignments h where student_id = ?
                """, userId));
        result.put("examAssignments", rows("""
                select to_jsonb(e) - 'pool' - 'teacher_id'
                from exam_assignments e where student_id = ?
                """, userId));
        result.put("examAttempts", rows("""
                select to_jsonb(a) - 'session_token' - 'questions'
                from exam_attempts a join exam_assignments e on e.id = a.assignment_id
                where e.student_id = ?
                """, userId));
        result.put("emailDelivery", rows("""
                select jsonb_build_object('status', status, 'created_at', created_at, 'sent_at', sent_at)
                from email_outbox where user_id = ?
                """, userId));
        return result;
    }

    @Transactional
    public void deleteAccount(long userId, String currentPassword) {
        // The webhook processor locks the checkout order before locking its owner.
        jdbc.queryForList("select id from paddle_checkout_orders where user_id = ? order by id for update", userId);
        User user = users.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwords.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (user.getRole() != Role.STUDENT) {
            throw new BadRequestException("Contact the privacy team to delete a staff account");
        }

        // Older outbox rows contain the address only inside the encrypted payload.
        List<Long> legacyMailIds = jdbc.query("select id, payload from email_outbox where user_id is null",
                (rs, row) -> user.getEmail().equalsIgnoreCase(mailCipher.decrypt(rs.getBytes("payload")).toEmail())
                        ? rs.getLong("id") : null);
        for (Long mailId : legacyMailIds) {
            if (mailId != null) {
                jdbc.update("delete from email_outbox where id = ?", mailId);
            }
        }

        // Replies from other users become independent threads when their parent is erased.
        jdbc.update("""
                with recursive replies(id, depth) as (
                    select c.id, 0 from comments c join comments parent on parent.id = c.parent_id
                    where parent.user_id = ? and c.user_id <> ?
                    union all
                    select c.id, replies.depth + 1 from comments c join replies on replies.id = c.parent_id
                    where c.user_id <> ?
                )
                update comments c set depth = replies.depth from replies where c.id = replies.id
                """, userId, userId, userId);
        jdbc.update("""
                update comments c set
                    upvotes = greatest(0, c.upvotes - case when v.vote_value = 1 then 1 else 0 end),
                    downvotes = greatest(0, c.downvotes - case when v.vote_value = -1 then 1 else 0 end)
                from comment_votes v where v.comment_id = c.id and v.user_id = ? and c.user_id <> ?
                """, userId, userId);

        jdbc.update("""
                update paddle_webhook_events e set
                    payload = jsonb_build_object('data', jsonb_strip_nulls(jsonb_build_object(
                        'id', e.payload #> '{data,id}', 'transaction_id', e.payload #> '{data,transaction_id}'))),
                    status = 'IGNORED', processed_at = now(), last_error = 'Checkout account deleted',
                    processing_owner = null, processing_started_at = null, processing_lease_until = null
                where (e.payload #>> '{data,id}' in (
                        select paddle_transaction_id from paddle_checkout_orders where user_id = ?
                        union select provider_transaction_id from payments where user_id = ?))
                   or (e.payload #>> '{data,transaction_id}' in (
                        select paddle_transaction_id from paddle_checkout_orders where user_id = ?
                        union select provider_transaction_id from payments where user_id = ?))
                """, userId, userId, userId, userId);
        jdbc.update("""
                update paddle_adjustments set payload = '{}'::jsonb
                where payment_id in (select id from payments where user_id = ?)
                """, userId);
        jdbc.update("update paddle_checkout_orders set checkout_url = null where user_id = ?", userId);
        jdbc.update("delete from users where id = ?", userId);

        String avatar = user.getAvatarUrl();
        if (avatar != null) {
            TransactionCallbacks.afterCommit(() -> files.deleteFile(avatar));
        }
    }

    private List<Map<String, Object>> rows(String sql, long userId) {
        return jdbc.query(sql, (rs, row) -> {
            try {
                return json.readValue(rs.getString(1), new TypeReference<Map<String, Object>>() {});
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException("Could not read account export data", exception);
            }
        }, userId);
    }
}
