# Diagnostic exams

The frontend exposes `/exams` to students and staff. The API lives at `/api/exams`.
Deploy both repositories together; Flyway migrations V36 and V37 create the
assignment, attempt, and reusable template tables. No existing student data is
modified and no exams are assigned by the migration or seed script.

## Teacher workflow

1. Connect with the student using the existing Homework invitations.
2. Create staff-only problems using the existing problem editor. Exams support
   numeric answers (including fractions), exact text answers, multiple choice,
   and question/option images. Interactive embeds are excluded.
3. Load `diagnostic-exams-seed.sql` after migration V36 to make five prepared
   exam templates available. Choose **Exams → Assign exam**, then select a
   template and connected student. For a custom exam, choose the student,
   school or olympiad track, duration, question count, and private problem pool.
   Label custom items with a consistent domain and skill, such as
   `geometry / similar triangles`.
   The seed now contains 120 private problems, 24 in each template. It can be
   rerun to expand an older 15-problem template without creating duplicate
   problems. Existing assignments keep their original question snapshots.
4. Include at least three items per domain and enough slots to cover them. Aim for
   six to ten items per domain across different difficulty levels. A pool larger
   than the exam permits fresh follow-up forms.
5. Open the exam to see results. **Grant one additional attempt** preserves all
   previous results and gives exactly one extra chance. Only the assigning teacher
   can do this, including when another account is an administrator.
6. **Assign follow-up assessment** copies the blueprint into a new assignment.
   For a different blueprint, create a new exam with the same domain/skill names.

Both student and assigning teacher can see the same score, uncertainty intervals,
topic/skill evidence, suggested teaching priorities, and assessment history.

## Attempt integrity

The database holds an absolute deadline; browser time cannot extend it. Every
mutation locks the assignment row, and the database enforces a single active
attempt per assignment. Answer snapshots and reports survive changes to the
original problems. Responses never expose answer keys or explanations.

Fullscreen must succeed before starting. Leaving fullscreen, switching tabs,
reloading, navigating away, or closing the exam ends the attempt. A ten-second
heartbeat and 45-second lease handle closed browsers and lost connections.
A scheduled sweeper checks expired attempts every fifteen seconds, while every
exam read/write also enforces expiry immediately. An interrupted attempt cannot
be resumed. Browser shutdown delivery is best effort; the server lease is the
fallback. Finish requests identify the attempt so old requests cannot close a
new retake. Network interruptions may require a teacher-granted retake.

Answers save on option selection and text-field blur. Submission waits for queued
saves and refuses to silently submit known failed saves before the deadline.
An interrupted attempt scores only answers already accepted by the server.

Fullscreen is a browser workflow, not tamper-proof proctoring. A modified client,
another device, or another person cannot be ruled out. Keep source problems
private and avoid separately assigning the same items with solutions before an
exam. Do not infer misconduct from an interruption alone.

## Diagnostic model: `diagnostic-grid-v1`

Each topic and skill has an independent posterior over the shared difficulty
scale 1–7 in increments of 0.05. The prior is a truncated normal with mean 4 and
standard deviation 2. An item's success probability is

`guess + (1 - guess) / (1 + exp(-(ability - difficulty)))`.

`guess` is zero for text/numeric items and `1 / option count` for multiple choice.
The report stores the posterior mean, central 90% credible interval, and evidence
counts. Fewer than four answered items is marked limited evidence. Missing
answers count as zero in the ordinary exam percentage but do not enter the
ability likelihood. Speed does not increase or decrease the ability estimate.

Question selection adapts **between assessments**, not during an attempt. It
balances domains, samples a spread of difficulty around the most recent eligible
estimate for each domain, and prioritizes unseen items. Initial target levels are 3 for school and 5 for
olympiad preparation. Only fully answered submitted/timed-out attempts influence
future targeting. School and olympiad history are kept separate, as are teachers.

Progress comparisons require four answered items per domain and use interval
overlap to avoid presenting small estimated changes as established improvement.
Interrupted or incomplete attempts remain visible but are excluded. Repeated
questions can confound learning with familiarity; prefer larger fresh pools.

These are exploratory estimates using teacher-assigned difficulty, not calibrated
psychometric scores, grade equivalents, percentiles, or diagnoses. The model has
not been validated against real student outcomes. Question quality and consistent
difficulty labels matter. Exact text matching does not evaluate mathematical
proofs; assess olympiad reasoning separately with teacher-reviewed written work.

## Validation

`ExamDiagnosticsTest` checks difficulty adjustment, uncertainty, missing evidence,
domain separation, balanced selection, personalization, and fresh-item preference.
`ExamServiceTest` checks ownership, session tokens, deadlines, lost heartbeats,
retake control, and answer-key exclusion. `ExamPersistenceIT` exercises Flyway and
Hibernate validation against PostgreSQL plus a full assignment/start/answer/
finish/report/retake round trip. It uses Testcontainers by default; a dedicated
local test database can be supplied with `spring.datasource.*` system properties.

Frontend `ExamsPage.test.jsx` checks fullscreen termination, saving without
correctness feedback, and reporting uncertainty/incomplete history. Production
build and a mocked-API browser flow provide additional interface verification.
