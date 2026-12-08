-- Five teacher-assigned diagnostic exams for ONE connected student.
-- Requires application migrations through V36__diagnostic_exams.sql.
-- Change the two 0 values below to actual users.id values before running.
-- The teacher must have role TEACHER or ADMIN, the student role STUDENT, and
-- teacher_students must contain their accepted connection.
-- To find valid IDs before running, use:
-- SELECT ts.teacher_id, teacher.email AS teacher_email,
--        ts.student_id, student.email AS student_email
-- FROM teacher_students ts
-- JOIN users teacher ON teacher.id=ts.teacher_id
-- JOIN users student ON student.id=ts.student_id
-- WHERE ts.accepted;
-- Run again with another pair of IDs to assign the same five blueprints to
-- another student. The private problem bank is reused across students.
-- Run the entire file in one transaction. Safe to rerun: seed codes and
-- assignment titles prevent duplicates. Existing attempts are never changed.
BEGIN;

CREATE TEMP TABLE exam_seed_target (teacher_id BIGINT, student_id BIGINT) ON COMMIT DROP;
INSERT INTO exam_seed_target VALUES (0, 0); -- EDIT: teacher ID, student ID

DO $validate$
BEGIN
  IF to_regclass('public.exam_assignments') IS NULL THEN
    RAISE EXCEPTION 'Run application migrations through V36 before seeding exams';
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM exam_seed_target t
    JOIN users teacher ON teacher.id=t.teacher_id AND teacher.role IN ('TEACHER','ADMIN') AND teacher.active
    JOIN users student ON student.id=t.student_id AND student.role='STUDENT' AND student.active
    JOIN teacher_students link ON link.teacher_id=t.teacher_id AND link.student_id=t.student_id AND link.accepted
  ) THEN
    RAISE EXCEPTION 'Set valid teacher/student IDs with an accepted teacher_students connection';
  END IF;
END $validate$;

-- This small registry makes question insertion idempotent and preserves stable
-- IDs for future follow-up exams. It is independent of Flyway migrations.
CREATE TABLE IF NOT EXISTS exam_seed_problem_refs (
  code VARCHAR(40) PRIMARY KEY,
  problem_id BIGINT NOT NULL UNIQUE REFERENCES problems(id) ON DELETE CASCADE
);

CREATE TEMP TABLE exam_seed_blueprints (
 code TEXT PRIMARY KEY, title TEXT NOT NULL, track TEXT NOT NULL,
 minutes INTEGER NOT NULL, question_count INTEGER NOT NULL
) ON COMMIT DROP;
INSERT INTO exam_seed_blueprints VALUES
 ('foundation','Foundations: starting point','SCHOOL',55,12),
 ('core','School mathematics: core concepts','SCHOOL',65,12),
 ('advanced','School mathematics: advanced applications','SCHOOL',75,12),
 ('olympiad_entry','Olympiad: entry diagnostic','OLYMPIAD',80,12),
 ('olympiad_challenge','Olympiad: challenge diagnostic','OLYMPIAD',100,12);

-- level 1..7 matches DifficultyLevel. Answers are exact numeric values;
-- fractions and decimals are accepted by the existing AnswerChecker.
CREATE TEMP TABLE exam_seed_items (
 code TEXT PRIMARY KEY, exam_code TEXT NOT NULL REFERENCES exam_seed_blueprints(code),
 domain TEXT NOT NULL, skill TEXT NOT NULL, level INTEGER NOT NULL CHECK(level BETWEEN 1 AND 7),
 question TEXT NOT NULL, answer TEXT NOT NULL, explanation TEXT NOT NULL
) ON COMMIT DROP;
INSERT INTO exam_seed_items VALUES
-- Foundations: arithmetic, algebra, geometry. Five per domain; four selected.
('F01','foundation','arithmetic','fractions',1,'Calculate $\\frac{3}{4}+\\frac{1}{8}$.','7/8','Use a common denominator of 8: 6/8 + 1/8 = 7/8.'),
('F02','foundation','arithmetic','fractions',2,'Calculate $\\frac{5}{6}-\\frac{1}{4}$.','7/12','With denominator 12, subtract 10/12 - 3/12 = 7/12.'),
('F03','foundation','arithmetic','percentages',2,'A jacket costs 80. Its price is reduced by 15%. What is the new price?','68','The reduction is 0.15 times 80 = 12, so the new price is 68.'),
('F04','foundation','arithmetic','ratio',3,'Red and blue counters are in the ratio 3:5. There are 32 counters. How many are blue?','20','Eight equal parts make 32, so each part is 4 and blue has 5 times 4 = 20.'),
('F05','foundation','arithmetic','percentages',3,'A price increases by 20% and then decreases by 20%. What percent of the original price remains?','96','Multiply by 1.2 and 0.8. The result is 0.96 of the original price.'),
('F06','foundation','algebra','linear equations',1,'Solve $3x+7=22$. Give the value of $x$.','5','Subtract 7 and divide by 3: x = 5.'),
('F07','foundation','algebra','linear equations',2,'Solve $5(x-2)=3x+6$. Give the value of $x$.','8','Expand to 5x-10=3x+6, so 2x=16.'),
('F08','foundation','algebra','substitution',2,'If $a=-2$ and $b=3$, calculate $a^2-2ab+b^2$.','25','The expression is (a-b)^2 = (-5)^2 = 25.'),
('F09','foundation','algebra','sequences',3,'The sequence is 4, 7, 10, 13, ... . What is its 20th term?','61','The nth term is 4+3(n-1); at n=20 it is 61.'),
('F10','foundation','algebra','linear equations',3,'Two numbers sum to 31 and differ by 7. What is the larger number?','19','Add the equations to obtain twice the larger number = 38.'),
('F11','foundation','geometry','angles',1,'Two angles form a straight line. One is 63 degrees. How many degrees is the other?','117','Angles on a straight line total 180 degrees.'),
('F12','foundation','geometry','area',2,'A rectangle is 8 cm by 5 cm. What is its area in square centimetres?','40','Area equals length times width: 8 times 5 = 40.'),
('F13','foundation','geometry','triangles',2,'A triangle has angles 42 and 68 degrees. Find its third angle in degrees.','70','Triangle angles total 180, so 180-42-68=70.'),
('F14','foundation','geometry','pythagoras',3,'A right triangle has legs of length 6 and 8. Find the hypotenuse.','10','By Pythagoras, c^2=6^2+8^2=100, so c=10.'),
('F15','foundation','geometry','similarity',3,'Two similar triangles have corresponding side lengths 4 and 10. A second side of the smaller triangle is 6. Find the corresponding larger side.','15','The scale factor is 10/4=2.5, and 6 times 2.5 = 15.'),

-- Core school mathematics: algebra, geometry, data and probability.
('C01','core','algebra','quadratics',3,'Solve $x^2-5x+6=0$. Give the larger root.','3','Factor as (x-2)(x-3)=0; the larger root is 3.'),
('C02','core','algebra','quadratics',4,'The quadratic $x^2-6x+k$ has one repeated root. Find $k$.','9','Its vertex is at x=3; substituting gives k=9. Equivalently the discriminant is zero.'),
('C03','core','algebra','systems',3,'Solve $2x+y=11$ and $x-y=1$. Give $x$.','4','Add the equations: 3x=12, hence x=4.'),
('C04','core','algebra','functions',4,'If $f(x)=2x^2-3x+1$, find $f(-2)$.','15','Substitute -2: 2(4)+6+1=15.'),
('C05','core','algebra','exponents',4,'Solve $2^{x+1}=32$. Give $x$.','4','32=2^5, so x+1=5.'),
('C06','core','geometry','circles',3,'A circle has radius 7. Give its area divided by $\\pi$.','49','Area is pi times r squared, so area/pi = 49.'),
('C07','core','geometry','similarity',4,'Similar figures have area ratio 9:25. The smaller has a corresponding side of 12. Find the larger side.','20','The length ratio is the square root of 9:25, or 3:5. Thus 12 times 5/3 = 20.'),
('C08','core','geometry','coordinate geometry',4,'Find the squared distance between $(1,2)$ and $(5,7)$.','41','The horizontal and vertical differences are 4 and 5; squared distance is 16+25.'),
('C09','core','geometry','triangles',4,'A triangle has base 12 and height 7. Find its area.','42','One half times 12 times 7 = 42.'),
('C10','core','geometry','coordinate geometry',5,'A line through $(2,3)$ and $(6,11)$ has equation $y=mx+b$. Find $b$.','-1','Its slope is (11-3)/(6-2)=2; 3=2(2)+b gives b=-1.'),
('C11','core','data and probability','mean',3,'The values 3, 5, 8, and $x$ have mean 6. Find $x$.','8','Their total must be 24. The first three sum to 16.'),
('C12','core','data and probability','probability',3,'A bag has 3 red and 5 blue balls. Find the probability of one red ball on a random draw.','3/8','Three of the eight equally likely balls are red.'),
('C13','core','data and probability','probability',4,'Two fair coins are flipped. Find the probability of exactly one head.','1/2','HT and TH are two of four equally likely outcomes.'),
('C14','core','data and probability','probability',4,'Two dice are rolled. Find the probability that their sum is 7.','1/6','Six ordered outcomes out of 36 have sum 7.'),
('C15','core','data and probability','weighted mean',5,'A class has 10 students averaging 70 and 15 students averaging 80. Find the combined average.','76','The weighted total is 10(70)+15(80)=1900; divide by 25.'),

-- Advanced school mathematics: functions, trigonometry, counting.
('A01','advanced','functions','composition',4,'Let $f(x)=2x-1$ and $g(x)=x^2$. Find $f(g(3))$.','17','g(3)=9 and f(9)=17.'),
('A02','advanced','functions','inverses',5,'For $f(x)=3x-4$, find $f^{-1}(11)$.','5','Solve 3x-4=11, giving x=5.'),
('A03','advanced','functions','exponents',5,'Solve $9^x=27$.','3/2','Write both sides as powers of 3: 3^(2x)=3^3.'),
('A04','advanced','functions','quadratics',5,'The minimum value of $x^2-8x+19$ is what number?','3','Complete the square: (x-4)^2+3.'),
('A05','advanced','functions','sequences',6,'An arithmetic sequence has $a_3=11$ and $a_8=31$. Find $a_{20}$.','79','The common difference is (31-11)/5=4; a_20=11+17(4)=79.'),
('A06','advanced','trigonometry','right triangles',4,'In a right triangle, an angle has opposite side 5 and hypotenuse 13. Find its sine.','5/13','Sine equals opposite divided by hypotenuse.'),
('A07','advanced','trigonometry','special angles',5,'Find $2\\sin(30^\\circ)+\\cos(60^\\circ)$.','3/2','sin 30 = 1/2 and cos 60 = 1/2; the total is 3/2.'),
('A08','advanced','trigonometry','right triangles',5,'A 10 m ladder makes a 30 degree angle with the ground. How high does it reach?','5','Height is 10 sin 30 = 5.'),
('A09','advanced','trigonometry','identities',6,'If $\\sin(\\theta)=3/5$ and $\\theta$ is acute, find $\\cos(\\theta)$.','4/5','Use sin squared + cos squared = 1 and the positive acute-angle root.'),
('A10','advanced','trigonometry','area',6,'A triangle has sides 8 and 10 with included angle 30 degrees. Find its area.','20','Area is (1/2)(8)(10)sin 30 = 20.'),
('A11','advanced','counting and probability','permutations',4,'How many three-digit numbers have distinct digits chosen from 1, 2, 3, 4, 5?','60','There are 5 choices, then 4, then 3: 5 times 4 times 3.'),
('A12','advanced','counting and probability','combinations',5,'How many ways can three students be selected from seven?','35','The count is 7 choose 3 = 35.'),
('A13','advanced','counting and probability','probability',5,'Two cards are drawn without replacement from a standard 52-card deck. What is the probability that both are aces?','1/221','The probability is (4/52)(3/51)=1/221.'),
('A14','advanced','counting and probability','combinations',6,'How many four-letter strings from A, B, C, D, E, F have exactly two A letters?','375','Choose the two A positions in 6 ways; fill the other two with any of five non-A letters: 6 times 25.'),
('A15','advanced','counting and probability','conditional probability',6,'A fair die is rolled. Given that the result is even, what is the probability it exceeds 3?','2/3','Among the even outcomes 2, 4, 6, the favourable ones are 4 and 6.'),

-- Olympiad entry: number theory, combinatorics, geometry.
('O01','olympiad_entry','number theory','modular arithmetic',4,'Find the remainder when $7^{202}$ is divided by 5.','4','Modulo 5, 7 is 2. Powers of 2 repeat every four steps and 202 leaves remainder 2 modulo 4.'),
('O02','olympiad_entry','number theory','gcd',4,'Find $\\gcd(252,198)$.','18','Euclid gives 252-198=54, 198=3(54)+36, and 54=36+18.'),
('O03','olympiad_entry','number theory','divisors',5,'How many positive divisors does 360 have?','24','Factor 360=2^3 times 3^2 times 5. The divisor count is (3+1)(2+1)(1+1)=24.'),
('O04','olympiad_entry','number theory','modular arithmetic',5,'Find the smallest positive multiple of 6 that leaves remainder 4 when divided by 5.','24','Check 6, 12, 18, 24; only 24 leaves remainder 4 modulo 5.'),
('O05','olympiad_entry','number theory','cyclic powers',6,'Find the remainder when $3^{100}+4^{100}$ is divided by 5.','2','Both bases have fourth power 1 modulo 5. Since 100 is divisible by 4, the sum is 1+1.'),
('O06','olympiad_entry','combinatorics','combinations',4,'How many four-person committees can be formed from nine people?','126','Choose 4 of 9: 9!/(4!5!)=126.'),
('O07','olympiad_entry','combinatorics','multiset permutations',5,'How many distinct arrangements are there of the letters in LEVEL?','30','There are five letters with L repeated twice and E repeated twice: 5!/(2!2!)=30.'),
('O08','olympiad_entry','combinatorics','no-adjacency counting',5,'How many binary strings of length 7 contain exactly three 1s, with no two 1s adjacent?','10','Choose three of the five available slots after accounting for the two required separating zeros: C(5,3)=10.'),
('O09','olympiad_entry','combinatorics','symmetry',5,'Four distinct books are placed in a row. In how many orders does book A appear before book B?','12','There are 4!=24 orders, and swapping A and B pairs each order with one of the opposite kind.'),
('O10','olympiad_entry','combinatorics','lattice paths',6,'How many shortest grid paths lead from $(0,0)$ to $(4,3)$ using only right and up steps?','35','Every path chooses positions of the three up steps among seven steps: C(7,3)=35.'),
('O11','olympiad_entry','geometry','regular polygons',4,'Find one interior angle, in degrees, of a regular 12-sided polygon.','150','The exterior angle is 360/12=30 degrees, so the interior angle is 150 degrees.'),
('O12','olympiad_entry','geometry','coordinate area',5,'Find the area of the triangle with vertices $(0,0)$, $(6,0)$ and $(2,5)$.','15','Use base 6 and perpendicular height 5: area is 6(5)/2.'),
('O13','olympiad_entry','geometry','right triangles',5,'An altitude from the right angle to the hypotenuse splits the hypotenuse into lengths 4 and 9. Find the altitude.','6','The altitude squared equals the product of the two segments: h^2=4(9).'),
('O14','olympiad_entry','geometry','circle chords',6,'A circle has radius 5. A chord is at distance 3 from the centre. Find the chord length.','8','Half the chord is a leg of a 3-4-5 right triangle, so the whole chord is 8.'),
('O15','olympiad_entry','geometry','heron formula',6,'A triangle has side lengths 13, 14 and 15. Find its area.','84','The semiperimeter is 21. Heron gives sqrt(21*8*7*6)=84.'),

-- Olympiad challenge: number theory, combinatorics, algebraic identities.
('X01','olympiad_challenge','number theory','prime valuations',5,'How many trailing zeroes are in $100!$?','24','Count factors of 5: floor(100/5)+floor(100/25)=20+4.'),
('X02','olympiad_challenge','number theory','modular cycles',6,'Find the remainder when $2^{100}$ is divided by 13.','3','2^12 is 1 modulo 13; 100 leaves remainder 4 modulo 12, and 2^4=16 is 3 modulo 13.'),
('X03','olympiad_challenge','number theory','congruences',6,'How many integers $x$ with $0\\leq x<60$ satisfy $x\\equiv1\\pmod4$ and $x\\equiv2\\pmod5$?','3','The solution is 17 modulo 20; 17, 37 and 57 lie in the required range.'),
('X04','olympiad_challenge','number theory','divisor structure',7,'Find the smallest positive integer with exactly 12 positive divisors.','60','The possible prime-exponent patterns are 11, 5+1, 3+2, or 2+1+1. The smallest candidate is 2^2*3*5=60.'),
('X05','olympiad_challenge','number theory','coprimality',7,'How many ordered pairs of positive integers $(x,y)$ satisfy $x+y=30$ and $\\gcd(x,y)=1$?','8','Since gcd(x,30-x)=gcd(x,30), count the positive integers below 30 coprime to 30: phi(30)=8.'),
('X06','olympiad_challenge','combinatorics','inclusion-exclusion',5,'Four distinct objects are distributed between two labelled boxes, with neither box empty. How many distributions are possible?','14','There are 2^4 assignments. Exclude the two assignments putting everything in one box.'),
('X07','olympiad_challenge','combinatorics','multiset permutations',6,'How many distinct arrangements are there of the letters in BANANA?','60','There are 6!/(3!2!)=60 distinct arrangements.'),
('X08','olympiad_challenge','combinatorics','no-adjacency counting',6,'In how many ways can three positions be selected from 10 consecutive positions so that no two selected positions are adjacent?','56','Removing the two mandatory gaps converts the count to C(8,3)=56.'),
('X09','olympiad_challenge','combinatorics','ballot paths',7,'A path from $(0,0)$ to $(5,4)$ uses only right and up steps and never goes above $y=x$. How many such paths are there?','42','Reflection counts invalid paths. Valid paths equal C(9,4)-C(9,3)=126-84=42.'),
('X10','olympiad_challenge','combinatorics','derangements',7,'Four people each have one distinct hat. In how many assignments does nobody receive their own hat?','9','Inclusion-exclusion gives 4!-C(4,1)3!+C(4,2)2!-C(4,3)1!+1=9.'),
('X11','olympiad_challenge','algebra','symmetric identities',5,'If $x+1/x=3$, find $x^2+1/x^2$.','7','Square the given equation and subtract 2: 9-2=7.'),
('X12','olympiad_challenge','algebra','symmetric identities',6,'If $a+b=8$ and $ab=12$, find $a^3+b^3$.','224','Use a^3+b^3=(a+b)^3-3ab(a+b)=512-288.'),
('X13','olympiad_challenge','algebra','series',6,'Find the positive integer $n$ such that $1+2+\\cdots+n=210$.','20','Solve n(n+1)/2=210; 20 times 21 equals 420.'),
('X14','olympiad_challenge','algebra','root identities',7,'If $x,y$ are the roots of $t^2-5t+1=0$, find $x^4+y^4$.','527','x+y=5 and xy=1. Thus x^2+y^2=23 and x^4+y^4=23^2-2=527.'),
('X15','olympiad_challenge','algebra','inequalities',7,'For positive $x,y$ with $xy=16$, find the smallest possible value of $x+y$.','8','AM-GM gives x+y at least 2sqrt(16)=8, attained at x=y=4.');

DO $checks$
BEGIN
  IF (SELECT count(*) FROM exam_seed_items) <> 75 THEN
    RAISE EXCEPTION 'Expected exactly 75 exam questions';
  END IF;
  IF EXISTS (SELECT 1 FROM exam_seed_items GROUP BY exam_code,domain HAVING count(*) <> 5) THEN
    RAISE EXCEPTION 'Every blueprint must have five questions in each domain';
  END IF;
END $checks$;

-- Save private problems, preserving an existing code on reruns.
DO $insert_questions$
DECLARE item RECORD; new_id BIGINT;
BEGIN
  FOR item IN SELECT * FROM exam_seed_items ORDER BY code LOOP
    IF NOT EXISTS (SELECT 1 FROM exam_seed_problem_refs WHERE code=item.code) THEN
      INSERT INTO problems (question_text,problem_type,difficulty_level,correct_answer,
                            explanation,staff_only,order_index,xp_reward)
      VALUES (replace(item.question,repeat(chr(92),2),chr(92)),'NUMERIC',
              (ARRAY['LEVEL_1_BEGINNER','LEVEL_2_ELEMENTARY','LEVEL_3_INTERMEDIATE',
                     'LEVEL_4_UPPER_INTERMEDIATE','LEVEL_5_ADVANCED','LEVEL_6_EXPERT',
                     'LEVEL_7_MASTER'])[item.level],
              item.answer,item.explanation,TRUE,0,0)
      RETURNING id INTO new_id;
      INSERT INTO exam_seed_problem_refs (code,problem_id) VALUES (item.code,new_id);
    END IF;
  END LOOP;
END $insert_questions$;

-- Pool JSON matches ExamQuestion and HomeworkQuestion records exactly.
-- The server will choose 12 balanced items from each 15-item private pool.
WITH pools AS (
 SELECT item.exam_code,
        jsonb_agg(jsonb_build_object(
          'domain',item.domain,'skill',item.skill,'difficulty',item.level,
          'problem',jsonb_build_object(
            'problemId',problem.id,'questionText',problem.question_text,
            'questionImagePath',problem.question_image_path,'type',problem.problem_type,
            'embedType',NULL,'embedRef',NULL,
            'correctAnswer',problem.correct_answer,'tolerance',problem.answer_tolerance,
            'explanation',problem.explanation,'explanationImagePath',problem.explanation_image_path,
            'options','[]'::jsonb,'points',1
          )
        ) ORDER BY item.code) AS pool
 FROM exam_seed_items item
 JOIN exam_seed_problem_refs ref ON ref.code=item.code
 JOIN problems problem ON problem.id=ref.problem_id
 GROUP BY item.exam_code
)
INSERT INTO exam_assignments
 (teacher_id,student_id,title,track,duration_minutes,question_count,allowed_attempts,pool)
SELECT target.teacher_id,target.student_id,blueprint.title,blueprint.track,
       blueprint.minutes,blueprint.question_count,1,pools.pool
FROM exam_seed_target target
CROSS JOIN exam_seed_blueprints blueprint
JOIN pools ON pools.exam_code=blueprint.code
WHERE NOT EXISTS (
 SELECT 1 FROM exam_assignments existing
 WHERE existing.teacher_id=target.teacher_id AND existing.student_id=target.student_id
   AND existing.title=blueprint.title AND existing.track=blueprint.track
);

-- Expected: five rows with pool_size 15 and twelve questions per attempt.
SELECT e.id,e.title,e.track,e.duration_minutes,e.question_count,
       jsonb_array_length(e.pool) AS pool_size
FROM exam_assignments e CROSS JOIN exam_seed_target t
WHERE e.teacher_id=t.teacher_id AND e.student_id=t.student_id
  AND e.title IN (SELECT title FROM exam_seed_blueprints)
ORDER BY e.id;
COMMIT;
