-- MathWeb homework bank: 12 sets, 60 original auto-graded problems.
-- Requires migrations through V34 and the standard V6 category slugs.
-- Bank entries are private to their owner. Change this ID if needed.
-- All new problems are standalone and visible to staff only.
-- Run the complete script in one PostgreSQL transaction. No assignments are sent.
-- Re-running skips an entire set when its owner already has a set with that title.
BEGIN;

CREATE TEMP TABLE seed_homeworks (
  seq integer, title text, instructions text
) ON COMMIT DROP;
INSERT INTO seed_homeworks VALUES
 (1,'Linear Equations: First Steps','Solve each equation. Give a number or fraction.'),
 (2,'Algebra: Equations and Functions','Solve the equations and evaluate the functions.'),
 (3,'Algebra: Patterns and Polynomials','Find the requested values. Give exact answers.'),
 (4,'Geometry: Triangles','Give lengths and angles as numbers; angles are in degrees.'),
 (5,'Geometry: Shapes and Measures','Use the units stated in each question; enter numbers only.'),
 (6,'Number Theory: Divisibility and Factors','Enter a non-negative integer unless stated otherwise.'),
 (7,'Number Theory: Remainders and GCD','For remainders, give the least non-negative remainder.'),
 (8,'Combinatorics: Counting','Count distinct outcomes. Enter a whole number.'),
 (9,'Probability: Simple Events','Give exact probabilities as fractions or decimals.'),
 (10,'Mixed Foundations','Work through algebra, geometry, number theory and counting.'),
 (11,'Mixed Intermediate Challenge','Give exact numerical answers. Work from the easier questions to the harder ones.'),
 (12,'Algebra: Quadratics and Sequences','Give exact numerical answers; fractions are accepted.');

CREATE TEMP TABLE seed_homework_questions (
  homework integer, position integer, category_slug text, difficulty text, question text,
  answer text, explanation text, points integer
) ON COMMIT DROP;
INSERT INTO seed_homework_questions VALUES
 (1,1,'linear-equations','LEVEL_1_BEGINNER',$q$Solve $x+7=19$. What is $x$?$q$,'12',$q$Subtract 7 from both sides: $x=12$.$q$,1),
 (1,2,'linear-equations','LEVEL_1_BEGINNER',$q$Solve $3x=27$. What is $x$?$q$,'9',$q$Divide both sides by 3.$q$,1),
 (1,3,'linear-equations','LEVEL_1_BEGINNER',$q$Solve $2x+5=17$. What is $x$?$q$,'6',$q$Subtract 5 and divide by 2.$q$,2),
 (1,4,'linear-equations','LEVEL_2_ELEMENTARY',$q$Solve $5x-8=2x+13$. What is $x$?$q$,'7',$q$Collect terms: $3x=21$.$q$,2),
 (1,5,'linear-equations','LEVEL_2_ELEMENTARY',$q$Solve $\frac{x}{3}+4=\frac{11}{2}$. What is $x$?$q$,'9/2',$q$Subtract 4, then multiply $3/2$ by 3.$q$,3),

 (2,1,'linear-equations','LEVEL_1_BEGINNER',$q$Solve $4x+3=23$. What is $x$?$q$,'5',$q$Subtract 3 and divide by 4.$q$,1),
 (2,2,'functions','LEVEL_1_BEGINNER',$q$For $f(x)=2x+3$, find $f(5)$.$q$,'13',$q$Substitute 5: $2(5)+3=13$.$q$,1),
 (2,3,'functions','LEVEL_2_ELEMENTARY',$q$For $g(x)=x^2-4x$, find $g(-2)$.$q$,'12',$q$Substitute $-2$: $4+8=12$.$q$,2),
 (2,4,'systems-of-equations','LEVEL_2_ELEMENTARY',$q$If $x+y=11$ and $x-y=3$, find $x$.$q$,'7',$q$Add the equations to obtain $2x=14$.$q$,2),
 (2,5,'linear-equations','LEVEL_3_INTERMEDIATE',$q$Solve $\frac{2x-1}{3}=\frac{x+4}{2}$. What is $x$?$q$,'14',$q$Cross-multiply: $4x-2=3x+12$.$q$,3),

 (3,1,'sequences-and-series','LEVEL_1_BEGINNER',$q$What is the next term: $3,7,11,15,\ldots$?$q$,'19',$q$The common difference is 4.$q$,1),
 (3,2,'polynomials','LEVEL_2_ELEMENTARY',$q$If $P(x)=x^2+2x-1$, find $P(3)$.$q$,'14',$q$Calculate $9+6-1$.$q$,1),
 (3,3,'sequences-and-series','LEVEL_2_ELEMENTARY',$q$An arithmetic sequence starts at 5 and increases by 3. Find its tenth term.$q$,'32',$q$The tenth term is $5+9(3)=32$.$q$,2),
 (3,4,'polynomials','LEVEL_2_ELEMENTARY',$q$If $P(x)=x^2-5x+6$, find $P(4)$.$q$,'2',$q$Substitute 4: $16-20+6=2$.$q$,2),
 (3,5,'sequences-and-series','LEVEL_2_ELEMENTARY',$q$Find the sum of the first 20 positive integers.$q$,'210',$q$Use $n(n+1)/2$: $20\cdot21/2=210$.$q$,3),

 (4,1,'triangles','LEVEL_1_BEGINNER',$q$A triangle has angles $45^\circ$ and $65^\circ$. Find its third angle in degrees.$q$,'70',$q$The angles sum to $180^\circ$.$q$,1),
 (4,2,'triangles','LEVEL_1_BEGINNER',$q$A triangle has base 8 and height 5. Find its area.$q$,'20',$q$Area is $\frac12\cdot8\cdot5=20$.$q$,1),
 (4,3,'triangles','LEVEL_2_ELEMENTARY',$q$A right triangle has legs 6 and 8. Find the hypotenuse.$q$,'10',$q$By Pythagoras, $\sqrt{6^2+8^2}=10$.$q$,2),
 (4,4,'triangles','LEVEL_2_ELEMENTARY',$q$An isosceles triangle has vertex angle $40^\circ$. Find either base angle in degrees.$q$,'70',$q$The two equal angles total $140^\circ$.$q$,2),
 (4,5,'similarity-and-congruence','LEVEL_2_ELEMENTARY',$q$Similar triangles have corresponding sides 6 and 9. A second side of the smaller triangle is 10. Find the corresponding side of the larger triangle.$q$,'15',$q$The scale factor is $9/6=3/2$, so the side is 15.$q$,3),

 (5,1,'area-and-perimeter','LEVEL_1_BEGINNER',$q$A rectangle is 9 cm long and 4 cm wide. Find its perimeter in cm.$q$,'26',$q$The perimeter is $2(9+4)=26$.$q$,1),
 (5,2,'area-and-perimeter','LEVEL_1_BEGINNER',$q$A square has side 7 cm. Find its area in square cm.$q$,'49',$q$Square the side length.$q$,1),
 (5,3,'polygons','LEVEL_2_ELEMENTARY',$q$What is the sum of the interior angles of a pentagon, in degrees?$q$,'540',$q$A pentagon splits into three triangles: $3\cdot180=540$.$q$,2),
 (5,4,'circles','LEVEL_1_BEGINNER',$q$A circle has diameter 18 cm. Find its radius in cm.$q$,'9',$q$The radius is half the diameter.$q$,2),
 (5,5,'coordinate-geometry','LEVEL_3_INTERMEDIATE',$q$Find the distance between $(1,2)$ and $(7,10)$.$q$,'10',$q$The horizontal and vertical differences are 6 and 8; the distance is 10.$q$,3),

 (6,1,'divisibility','LEVEL_1_BEGINNER',$q$What is the smallest positive multiple of 7 greater than 20?$q$,'21',$q$The multiples begin 7, 14, 21.$q$,1),
 (6,2,'primes-and-factorization','LEVEL_1_BEGINNER',$q$How many positive factors does 13 have?$q$,'2',$q$13 is prime, so its only positive factors are 1 and 13.$q$,1),
 (6,3,'gcd-and-lcm','LEVEL_2_ELEMENTARY',$q$Find $\gcd(24,36)$.$q$,'12',$q$The greatest common divisor is 12.$q$,2),
 (6,4,'gcd-and-lcm','LEVEL_2_ELEMENTARY',$q$Find $\operatorname{lcm}(12,18)$.$q$,'36',$q$36 is the smallest positive common multiple.$q$,2),
 (6,5,'primes-and-factorization','LEVEL_3_INTERMEDIATE',$q$How many positive divisors does 72 have?$q$,'12',$q$Since $72=2^3\cdot3^2$, the divisor count is $(3+1)(2+1)=12$.$q$,3),

 (7,1,'modular-arithmetic','LEVEL_1_BEGINNER',$q$What is the remainder when 29 is divided by 5?$q$,'4',$q$Write $29=5\cdot5+4$.$q$,1),
 (7,2,'gcd-and-lcm','LEVEL_2_ELEMENTARY',$q$Find $\gcd(48,18)$.$q$,'6',$q$The Euclidean algorithm gives $48=2(18)+12$ and $18=12+6$.$q$,1),
 (7,3,'modular-arithmetic','LEVEL_2_ELEMENTARY',$q$What is the remainder when $3^4$ is divided by 7?$q$,'4',$q$$3^4=81=11\cdot7+4$.$q$,2),
 (7,4,'modular-arithmetic','LEVEL_3_INTERMEDIATE',$q$What is the remainder when $2^{10}$ is divided by 7?$q$,'2',$q$$2^3\equiv1\pmod7$, so $2^{10}\equiv2$.$q$,2),
 (7,5,'chinese-remainder-theorem','LEVEL_2_ELEMENTARY',$q$Find the least positive integer $n$ with $n\equiv2\pmod3$ and $n\equiv3\pmod5$.$q$,'8',$q$The positive integers congruent to 3 modulo 5 begin 3, 8; 8 is 2 modulo 3.$q$,3),

 (8,1,'counting-principles','LEVEL_1_BEGINNER',$q$A meal has one of 3 soups and one of 4 mains. How many meals are possible?$q$,'12',$q$Multiply the independent choices: $3\cdot4=12$.$q$,1),
 (8,2,'permutations','LEVEL_2_ELEMENTARY',$q$How many ways can 4 distinct books be arranged on a shelf?$q$,'24',$q$There are $4!=24$ arrangements.$q$,1),
 (8,3,'combinations','LEVEL_2_ELEMENTARY',$q$How many two-person teams can be chosen from 5 people?$q$,'10',$q$The count is $\binom52=10$.$q$,2),
 (8,4,'counting-principles','LEVEL_2_ELEMENTARY',$q$How many three-digit numbers can be formed using 1, 2, 3 and 4 without repeating a digit?$q$,'24',$q$There are $4\cdot3\cdot2=24$ choices.$q$,2),
 (8,5,'combinations','LEVEL_3_INTERMEDIATE',$q$How many three-person teams can be chosen from 8 people?$q$,'56',$q$$\binom83=8\cdot7\cdot6/(3\cdot2)=56$.$q$,3),

 (9,1,'probability','LEVEL_1_BEGINNER',$q$A fair coin is tossed once. What is the probability of heads?$q$,'1/2',$q$One of two equally likely outcomes is heads.$q$,1),
 (9,2,'probability','LEVEL_1_BEGINNER',$q$A fair six-sided die is rolled. What is the probability of rolling 5?$q$,'1/6',$q$One of six equally likely outcomes is 5.$q$,1),
 (9,3,'probability','LEVEL_2_ELEMENTARY',$q$A bag has 3 red and 2 blue balls. One is drawn uniformly. What is the probability it is blue?$q$,'2/5',$q$Two of the five balls are blue.$q$,2),
 (9,4,'probability','LEVEL_2_ELEMENTARY',$q$Two fair coins are tossed. What is the probability of exactly one head?$q$,'1/2',$q$HT and TH are two of four equally likely outcomes.$q$,2),
 (9,5,'probability','LEVEL_3_INTERMEDIATE',$q$A bag has 3 red and 2 blue balls. Two are drawn without replacement. What is the probability both are red?$q$,'3/10',$q$Multiply $3/5$ by $2/4$ to get $3/10$.$q$,3),

 (10,1,'linear-equations','LEVEL_1_BEGINNER',$q$Solve $x-9=8$. What is $x$?$q$,'17',$q$Add 9 to both sides.$q$,1),
 (10,2,'area-and-perimeter','LEVEL_1_BEGINNER',$q$Find the area of a rectangle with sides 6 and 4.$q$,'24',$q$Area is $6\cdot4=24$.$q$,1),
 (10,3,'divisibility','LEVEL_1_BEGINNER',$q$What is the remainder when 53 is divided by 6?$q$,'5',$q$$53=8\cdot6+5$.$q$,2),
 (10,4,'counting-principles','LEVEL_1_BEGINNER',$q$A code consists of one letter from A, B, C followed by one digit from 1, 2, 3, 4. How many codes are possible?$q$,'12',$q$There are $3\cdot4$ choices.$q$,2),
 (10,5,'probability','LEVEL_3_INTERMEDIATE',$q$Two fair dice are rolled. What is the probability that their sum is 7?$q$,'1/6',$q$Six of the 36 ordered outcomes have sum 7.$q$,3),

 (11,1,'functions','LEVEL_1_BEGINNER',$q$If $f(x)=3x-2$, find $f(6)$.$q$,'16',$q$Substitute 6 to obtain $18-2$.$q$,1),
 (11,2,'gcd-and-lcm','LEVEL_2_ELEMENTARY',$q$Find $\operatorname{lcm}(8,14)$.$q$,'56',$q$$8=2^3$ and $14=2\cdot7$, so the least common multiple is 56.$q$,1),
 (11,3,'coordinate-geometry','LEVEL_2_ELEMENTARY',$q$Find the slope of the line through $(2,3)$ and $(6,11)$.$q$,'2',$q$Slope is $(11-3)/(6-2)=2$.$q$,2),
 (11,4,'combinations','LEVEL_3_INTERMEDIATE',$q$How many four-person teams can be chosen from 7 people?$q$,'35',$q$$\binom74=\binom73=35$.$q$,2),
 (11,5,'modular-arithmetic','LEVEL_3_INTERMEDIATE',$q$Find the least non-negative remainder of $7^{100}$ upon division by 10.$q$,'1',$q$Powers of 7 modulo 10 repeat every four: 7, 9, 3, 1.$q$,3),

 (12,1,'quadratic-equations','LEVEL_1_BEGINNER',$q$What is the positive solution of $x^2=49$?$q$,'7',$q$The positive square root of 49 is 7.$q$,1),
 (12,2,'quadratic-equations','LEVEL_3_INTERMEDIATE',$q$What is the larger root of $x^2-5x+6=0$?$q$,'3',$q$Factor as $(x-2)(x-3)=0$.$q$,1),
 (12,3,'sequences-and-series','LEVEL_2_ELEMENTARY',$q$A sequence has first term 2 and common difference 5. Find its eighth term.$q$,'37',$q$The eighth term is $2+7(5)=37$.$q$,2),
 (12,4,'quadratic-equations','LEVEL_2_ELEMENTARY',$q$Find the sum of the roots of $2x^2-7x+3=0$.$q$,'7/2',$q$By Vieta's formula the sum is $-b/a=7/2$.$q$,2),
 (12,5,'sequences-and-series','LEVEL_2_ELEMENTARY',$q$A geometric sequence starts at 3 and has ratio 2. Find its sixth term.$q$,'96',$q$The sixth term is $3\cdot2^5=96$.$q$,3);

DO $seed$
DECLARE
  owner_id constant bigint := 1; -- Change to the intended ADMIN or TEACHER user ID.
  hw record; q record;
  category_id_value bigint; parent_id_value bigint; problem_id_value bigint;
  root_ids bigint[]; sub_ids bigint[]; snapshots jsonb; category_value bigint; subcategory_value bigint;
BEGIN
  PERFORM pg_advisory_xact_lock(hashtext('mathweb:homework-bank-seed-v1'), hashtext(owner_id::text));
  IF NOT EXISTS (SELECT 1 FROM users WHERE id = owner_id AND role IN ('ADMIN','TEACHER') AND active = true) THEN
    RAISE EXCEPTION 'Homework owner % is not an active admin or teacher. Change owner_id in the script.', owner_id;
  END IF;
  IF EXISTS (SELECT 1 FROM seed_homework_questions s LEFT JOIN categories c ON c.slug = s.category_slug LEFT JOIN categories parent ON parent.id = c.parent_id WHERE c.id IS NULL OR parent.id IS NULL OR parent.parent_id IS NOT NULL) THEN
    RAISE EXCEPTION 'A required subcategory is missing or no longer belongs to a main category; no homework was inserted.';
  END IF;
  FOR hw IN SELECT * FROM seed_homeworks ORDER BY seq LOOP
    IF EXISTS (SELECT 1 FROM homework_templates WHERE teacher_id = owner_id AND title = hw.title) THEN
      RAISE NOTICE 'Skipping existing homework: %', hw.title;
      CONTINUE;
    END IF;
    snapshots := '[]'::jsonb; root_ids := ARRAY[]::bigint[]; sub_ids := ARRAY[]::bigint[];
    FOR q IN SELECT * FROM seed_homework_questions WHERE homework = hw.seq ORDER BY position LOOP
      SELECT c.id, c.parent_id INTO STRICT category_id_value, parent_id_value FROM categories c WHERE c.slug = q.category_slug;
      IF NOT parent_id_value = ANY(root_ids) THEN root_ids := array_append(root_ids, parent_id_value); END IF;
      IF NOT category_id_value = ANY(sub_ids) THEN sub_ids := array_append(sub_ids, category_id_value); END IF;
      INSERT INTO problems (quest_id, question_text, problem_type, difficulty_level, correct_answer, explanation,
                            hints, order_index, xp_reward, is_start, category_id, staff_only)
      VALUES (NULL, q.question, 'NUMERIC', q.difficulty, q.answer, q.explanation, '[]'::jsonb, q.position, 0, false, category_id_value, true)
      RETURNING id INTO problem_id_value;
      INSERT INTO problem_categories (problem_id, category_id) VALUES (problem_id_value, parent_id_value), (problem_id_value, category_id_value);
      snapshots := snapshots || jsonb_build_array(jsonb_build_object(
        'problemId',problem_id_value,'questionText',q.question,'questionImagePath',NULL,'type','NUMERIC',
        'embedType',NULL,'embedRef',NULL,'correctAnswer',q.answer,'tolerance',NULL,'explanation',q.explanation,
        'explanationImagePath',NULL,'options','[]'::jsonb,'points',q.points));
    END LOOP;
    IF jsonb_array_length(snapshots) <> 5 THEN RAISE EXCEPTION 'Invalid question count for %', hw.title; END IF;
    category_value := CASE WHEN cardinality(root_ids)=1 THEN root_ids[1] ELSE NULL END;
    subcategory_value := CASE WHEN cardinality(root_ids)=1 AND cardinality(sub_ids)=1 THEN sub_ids[1] ELSE NULL END;
    INSERT INTO homework_templates (teacher_id, title, instructions, questions, category_id, subcategory_id, mixed_subcategories)
    VALUES (owner_id, hw.title, hw.instructions, snapshots, category_value, subcategory_value,
            cardinality(root_ids)=1 AND cardinality(sub_ids)>1);
    RAISE NOTICE 'Created homework: %', hw.title;
  END LOOP;
END $seed$;
COMMIT;
