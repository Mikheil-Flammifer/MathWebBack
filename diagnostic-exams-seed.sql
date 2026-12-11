-- Five reusable MathWeb diagnostic exam templates with progressive difficulty bands.
-- Run the entire file in the Neon SQL Editor after backend migration V36 or later.
-- The five existing template codes are updated in place for future assignments.
-- An assignment draws 12 questions (4 per domain) from a 24-question private pool.
-- Existing problem codes retain their IDs and revised prompts receive new codes.
-- Historical exam assignments, attempts and reports remain in their original snapshots.
--
-- Foundations           1-2  Direct arithmetic and short standard procedures.
-- Core school math      2-4  Mainly routine multi-step work, with one stretch item per domain.
-- Advanced school math  3-4  Standard secondary-school methods and combined applications.
-- Olympiad entry        3-5  Familiar contest tools with a non-routine problem per domain.
-- Olympiad challenge    4-6  A level-4 entry point, level-5 insights, and level-6 combinations.
BEGIN;

DO $validate$
BEGIN
  IF to_regclass('public.exam_assignments') IS NULL THEN
    RAISE EXCEPTION 'Deploy backend exam migration V36 before loading exam templates';
  END IF;
END
$validate$;

SELECT pg_advisory_xact_lock(hashtext('mathweb:diagnostic-exams-seed'));

-- Matches V37. Keeping this definition allows preloading on a database at V36.
CREATE TABLE IF NOT EXISTS public.exam_templates (
  code varchar(40) PRIMARY KEY,
  title varchar(200) NOT NULL,
  track varchar(20) NOT NULL CHECK (track IN ('SCHOOL', 'OLYMPIAD')),
  duration_minutes integer NOT NULL CHECK (duration_minutes BETWEEN 5 AND 240),
  question_count integer NOT NULL CHECK (question_count BETWEEN 6 AND 60),
  pool jsonb NOT NULL,
  created_at timestamp NOT NULL DEFAULT NOW(),
  updated_at timestamp
);

CREATE TABLE IF NOT EXISTS public.exam_seed_problem_refs (
  code varchar(40) PRIMARY KEY,
  problem_id bigint NOT NULL UNIQUE REFERENCES public.problems(id) ON DELETE CASCADE
);

CREATE TEMP TABLE exam_seed_blueprints (
  code text PRIMARY KEY,
  title text NOT NULL,
  track text NOT NULL,
  minutes integer NOT NULL,
  question_count integer NOT NULL,
  level_counts integer[] NOT NULL
) ON COMMIT DROP;

-- level_counts lists the number of questions at levels 1 through 7 in each domain.
INSERT INTO exam_seed_blueprints VALUES
  ('foundation', 'Foundations: starting point', 'SCHOOL', 55, 12, ARRAY[4,4,0,0,0,0,0]),
  ('core', 'School mathematics: core concepts', 'SCHOOL', 65, 12, ARRAY[0,2,5,1,0,0,0]),
  ('advanced', 'School mathematics: advanced applications', 'SCHOOL', 75, 12, ARRAY[0,0,4,4,0,0,0]),
  ('olympiad_entry', 'Olympiad: entry diagnostic', 'OLYMPIAD', 80, 12, ARRAY[0,0,3,4,1,0,0]),
  ('olympiad_challenge', 'Olympiad: challenge diagnostic', 'OLYMPIAD', 120, 12, ARRAY[0,0,0,1,4,3,0]);

CREATE TEMP TABLE exam_seed_items (
  code text PRIMARY KEY,
  exam_code text NOT NULL REFERENCES exam_seed_blueprints(code),
  domain text NOT NULL,
  skill text NOT NULL,
  level integer NOT NULL CHECK (level BETWEEN 1 AND 7),
  question text NOT NULL UNIQUE,
  answer text NOT NULL,
  explanation text NOT NULL
) ON COMMIT DROP;

INSERT INTO exam_seed_items VALUES
-- Foundation
-- Arithmetic
 ('F17', 'foundation', 'arithmetic', 'percentages', 1, $q$What is 25% of 36?$q$, '9', $q$One quarter of 36 is 9.$q$),
 ('F01', 'foundation', 'arithmetic', 'fractions', 2, $q$Calculate $\frac{3}{4}+\frac{1}{8}$.$q$, '7/8', $q$Use a common denominator of 8: 6/8 + 1/8 = 7/8.$q$),
 ('F03', 'foundation', 'arithmetic', 'percentages', 2, $q$A jacket costs 80. Its price is reduced by 15%. What is the new price?$q$, '68', $q$The reduction is 0.15 times 80 = 12, so the new price is 68.$q$),
 ('F04', 'foundation', 'arithmetic', 'ratio', 2, $q$Red and blue counters are in the ratio 3:5. There are 32 counters. How many are blue?$q$, '20', $q$Eight equal parts make 32, so each part is 4 and blue has 5 times 4 = 20.$q$),
 ('F16', 'foundation', 'arithmetic', 'fractions', 2, $q$Calculate $\frac{2}{3}\times\frac{9}{10}$.$q$, '3/5', $q$Multiply numerators and denominators to get 18/30, then simplify to 3/5.$q$),
 ('F25', 'foundation', 'arithmetic', 'integer arithmetic', 1, $q$Calculate $18-(-7)$.$q$, '25', $q$Subtracting negative seven is the same as adding seven: $18+7=25$.$q$),
 ('F26', 'foundation', 'arithmetic', 'fractions of quantities', 1, $q$Find $\frac18$ of $56$.$q$, '7', $q$Split 56 into eight equal parts: $56\div8=7$.$q$),
 ('F27', 'foundation', 'arithmetic', 'remainders', 1, $q$Thirty-four apples are packed into bags of five. How many apples are left unpacked after filling as many bags as possible?$q$, '4', $q$Six bags hold $6\cdot5=30$ apples, leaving four.$q$),
-- Algebra
 ('F06', 'foundation', 'algebra', 'linear equations', 1, $q$Solve $3x+7=22$. Give the value of $x$.$q$, '5', $q$Subtract 7 and divide by 3: x = 5.$q$),
 ('F19', 'foundation', 'algebra', 'linear equations', 1, $q$Solve $4(x+3)=28$. Give $x$.$q$, '4', $q$Divide by 4 to get x+3=7, hence x=4.$q$),
 ('F21', 'foundation', 'algebra', 'linear equations', 1, $q$Solve $\frac{x}{3}+5=11$. Give $x$.$q$, '18', $q$Subtract 5 to obtain x/3=6, then multiply by 3.$q$),
 ('F07', 'foundation', 'algebra', 'linear equations', 2, $q$Solve $5(x-2)=3x+6$. Give the value of $x$.$q$, '8', $q$Expand to 5x-10=3x+6, so 2x=16.$q$),
 ('F08', 'foundation', 'algebra', 'substitution', 2, $q$If $a=-2$ and $b=3$, calculate $a^2-2ab+b^2$.$q$, '25', $q$The expression is (a-b)^2 = (-5)^2 = 25.$q$),
 ('F10', 'foundation', 'algebra', 'linear equations', 2, $q$Two numbers sum to 31 and differ by 7. What is the larger number?$q$, '19', $q$Add the equations to obtain twice the larger number = 38.$q$),
 ('F20', 'foundation', 'algebra', 'sequences', 2, $q$The sequence begins 2, 5, 8, 11, ... . What is its 15th term?$q$, '44', $q$The nth term is 2+3(n-1), giving 44 at n=15.$q$),
 ('F28', 'foundation', 'algebra', 'substitution', 1, $q$If $f(x)=2x+1$, what is $f(6)$?$q$, '13', $q$Substitute 6 to get $2\cdot6+1=13$.$q$),
-- Geometry
 ('F11', 'foundation', 'geometry', 'angles', 1, $q$Two angles form a straight line. One is 63 degrees. How many degrees is the other?$q$, '117', $q$Angles on a straight line total 180 degrees.$q$),
 ('F12', 'foundation', 'geometry', 'area', 1, $q$A rectangle is 8 cm by 5 cm. What is its area in square centimetres?$q$, '40', $q$Area equals length times width: 8 times 5 = 40.$q$),
 ('F13', 'foundation', 'geometry', 'triangles', 1, $q$A triangle has angles 42 and 68 degrees. Find its third angle in degrees.$q$, '70', $q$Triangle angles total 180, so 180-42-68=70.$q$),
 ('C19', 'foundation', 'geometry', 'circles', 1, $q$A circle has diameter 14. Find its circumference divided by $\pi$.$q$, '14', $q$Circumference is pi times the diameter.$q$),
 ('F14', 'foundation', 'geometry', 'pythagoras', 2, $q$A right triangle has legs of length 6 and 8. Find the hypotenuse.$q$, '10', $q$By Pythagoras, c^2=6^2+8^2=100, so c=10.$q$),
 ('F15', 'foundation', 'geometry', 'similarity', 2, $q$Two similar triangles have corresponding side lengths 4 and 10. A second side of the smaller triangle is 6. Find the corresponding larger side.$q$, '15', $q$The scale factor is 10/4=2.5, and 6 times 2.5 = 15.$q$),
 ('F23', 'foundation', 'geometry', 'triangles', 2, $q$An isosceles triangle has an apex angle of 40 degrees. Find either base angle in degrees.$q$, '70', $q$The equal base angles share the remaining 140 degrees.$q$),
 ('F24', 'foundation', 'geometry', 'perimeter', 2, $q$A rectangle has perimeter 34 and length 10. Find its width.$q$, '7', $q$Half the perimeter is length plus width: 17=10+w.$q$),

-- Core
-- Algebra
 ('C04', 'core', 'algebra', 'functions', 2, $q$If $f(x)=2x^2-3x+1$, find $f(-2)$.$q$, '15', $q$Substitute -2: 2(4)+6+1=15.$q$),
 ('C05', 'core', 'algebra', 'exponents', 2, $q$Solve $2^{x+1}=32$. Give $x$.$q$, '4', $q$32=2^5, so x+1=5.$q$),
 ('C01', 'core', 'algebra', 'quadratics', 3, $q$Solve $x^2-5x+6=0$. Give the larger root.$q$, '3', $q$Factor as (x-2)(x-3)=0; the larger root is 3.$q$),
 ('C02', 'core', 'algebra', 'quadratics', 3, $q$The quadratic $x^2-6x+k$ has one repeated root. Find $k$.$q$, '9', $q$Its vertex is at x=3; substituting gives k=9. Equivalently the discriminant is zero.$q$),
 ('C03', 'core', 'algebra', 'systems', 3, $q$Solve $2x+y=11$ and $x-y=1$. Give $x$.$q$, '4', $q$Add the equations: 3x=12, hence x=4.$q$),
 ('C17', 'core', 'algebra', 'systems', 3, $q$Solve $3x+2y=16$ and $x-y=2$. Give $x$.$q$, '4', $q$Substitute y=x-2 into the first equation: 5x-4=16.$q$),
 ('X11', 'core', 'algebra', 'symmetric identities', 3, $q$If $x+1/x=3$, find $x^2+1/x^2$.$q$, '7', $q$Square the given equation and subtract 2: 9-2=7.$q$),
 ('C25', 'core', 'algebra', 'absolute value equations', 4, $q$Find the sum of the real solutions of $|2x-3|=x+4$.$q$, '20/3', $q$If $x\ge3/2$, solve $2x-3=x+4$ to get $7$. If $x<3/2$, solve $3-2x=x+4$ to get $-1/3$. Both satisfy their branch and the original equation, so the sum is $20/3$.$q$),
-- Geometry
 ('C06', 'core', 'geometry', 'circles', 2, $q$A circle has radius 7. Give its area divided by $\pi$.$q$, '49', $q$Area is pi times r squared, so area/pi = 49.$q$),
 ('C21', 'core', 'geometry', 'pythagoras', 2, $q$A right triangle has legs 5 and 12. Find its hypotenuse.$q$, '13', $q$The hypotenuse squared is 25+144=169.$q$),
 ('C07', 'core', 'geometry', 'similarity', 3, $q$Similar figures have area ratio 9:25. The smaller has a corresponding side of 12. Find the larger side.$q$, '20', $q$The length ratio is the square root of 9:25, or 3:5. Thus 12 times 5/3 = 20.$q$),
 ('C08', 'core', 'geometry', 'coordinate geometry', 3, $q$Find the squared distance between $(1,2)$ and $(5,7)$.$q$, '41', $q$The horizontal and vertical differences are 4 and 5; squared distance is 16+25.$q$),
 ('C10', 'core', 'geometry', 'coordinate geometry', 3, $q$A line through $(2,3)$ and $(6,11)$ has equation $y=mx+b$. Find $b$.$q$, '-1', $q$Its slope is (11-3)/(6-2)=2; 3=2(2)+b gives b=-1.$q$),
 ('C26', 'core', 'geometry', 'perimeter and area', 3, $q$A square has diagonal $10\sqrt2$. A rectangle has the same perimeter as the square and has width $6$. Find the area of the rectangle.$q$, '84', $q$The square has side $10$ and perimeter $40$. The rectangle therefore has length $20-6=14$ and area $14\cdot6=84$.$q$),
 ('C27', 'core', 'geometry', 'triangle angles', 3, $q$The three angles of a triangle, in degrees, are $2x+10$, $3x-5$ and $x+25$. Find the largest angle in degrees.$q$, '70', $q$Their sum is $6x+30=180$, so $x=25$. The angles are $60$, $70$ and $50$ degrees.$q$),
 ('O14', 'core', 'geometry', 'circle chords', 4, $q$A circle has radius 5. A chord is at distance 3 from the centre. Find the chord length.$q$, '8', $q$Half the chord is a leg of a 3-4-5 right triangle, so the whole chord is 8.$q$),
-- Data and probability
 ('C11', 'core', 'data and probability', 'mean', 2, $q$The values 3, 5, 8, and $x$ have mean 6. Find $x$.$q$, '8', $q$Their total must be 24. The first three sum to 16.$q$),
 ('C13', 'core', 'data and probability', 'probability', 2, $q$Two fair coins are flipped. Find the probability of exactly one head.$q$, '1/2', $q$HT and TH are two of four equally likely outcomes.$q$),
 ('C14', 'core', 'data and probability', 'probability', 3, $q$Two dice are rolled. Find the probability that their sum is 7.$q$, '1/6', $q$Six ordered outcomes out of 36 have sum 7.$q$),
 ('C15', 'core', 'data and probability', 'weighted mean', 3, $q$A class has 10 students averaging 70 and 15 students averaging 80. Find the combined average.$q$, '76', $q$The weighted total is 10(70)+15(80)=1900; divide by 25.$q$),
 ('C23', 'core', 'data and probability', 'probability', 3, $q$A bag has 4 red and 6 blue balls. Two balls are drawn without replacement. Find the probability that both are red.$q$, '2/15', $q$The probability is (4/10)(3/9)=2/15.$q$),
 ('C28', 'core', 'data and probability', 'weighted mean', 3, $q$Eight observations have mean 14. The first five have mean 12. The sixth and seventh observations are 15 and 17. Find the eighth observation.$q$, '20', $q$The total is $8\cdot14=112$. The first seven sum to $5\cdot12+15+17=92$, leaving $20$.$q$),
 ('C29', 'core', 'data and probability', 'probability with replacement', 3, $q$A box contains four red, three blue and two green counters. One counter is drawn uniformly and replaced, then another is drawn. What is the probability the colours match?$q$, '29/81', $q$The matching events are disjoint. Their probabilities add to $(4/9)^2+(3/9)^2+(2/9)^2=29/81$.$q$),
 ('C30', 'core', 'data and probability', 'conditional probability', 4, $q$In a class of 30 students, 18 play football, 14 play basketball and 6 play neither. If one football player is chosen uniformly, what is the probability that this student also plays basketball?$q$, '4/9', $q$The union contains $30-6=24$ students. Inclusion-exclusion gives $18+14-24=8$ who play both. The sample space is the 18 football players, so the probability is $8/18=4/9$.$q$),

-- Advanced
-- Functions
 ('A01', 'advanced', 'functions', 'composition', 3, $q$Let $f(x)=2x-1$ and $g(x)=x^2$. Find $f(g(3))$.$q$, '17', $q$g(3)=9 and f(9)=17.$q$),
 ('A03', 'advanced', 'functions', 'exponents', 3, $q$Solve $9^x=27$.$q$, '3/2', $q$Write both sides as powers of 3: 3^(2x)=3^3.$q$),
 ('A04', 'advanced', 'functions', 'quadratics', 3, $q$The minimum value of $x^2-8x+19$ is what number?$q$, '3', $q$Complete the square: (x-4)^2+3.$q$),
 ('A05', 'advanced', 'functions', 'sequences', 3, $q$An arithmetic sequence has $a_3=11$ and $a_8=31$. Find $a_{20}$.$q$, '79', $q$The common difference is (31-11)/5=4; a_20=11+17(4)=79.$q$),
 ('A25', 'advanced', 'functions', 'composition and inverses', 4, $q$Let $f(x)=(2x+3)/(x-1)$ for $x\ne1$. Find the real $x$ for which $f(f(x))=4$.$q$, '13/3', $q$Solving $f(t)=4$ gives $t=7/2$. Then $f(x)=7/2$ gives $4x+6=7x-7$ and hence $x=13/3$. Both inputs to $f$ are in its domain.$q$),
 ('A26', 'advanced', 'functions', 'logarithms', 4, $q$Solve $\log_2(x-1)+\log_2(x+2)=\log_2(18)$ for real $x$.$q$, '4', $q$The domain is $x>1$. Combine the logarithms to get $(x-1)(x+2)=18$, or $(x-4)(x+5)=0$. Only $4$ is in the domain.$q$),
 ('A27', 'advanced', 'functions', 'geometric sequences', 4, $q$An increasing geometric sequence of positive numbers has second term $6$. Its first three terms sum to $26$. Find the fourth term.$q$, '54', $q$With common ratio $r>1$, the sum is $6/r+6+6r=26$. Thus $3r^2-10r+3=0$, whose roots are $3$ and $1/3$. Use $r=3$ to get $6r^2=54$.$q$),
 ('A28', 'advanced', 'functions', 'piecewise minima', 4, $q$Find the minimum over all real $x$ of $x^2-4x+9+|x-1|$.$q$, '23/4', $q$For $x\ge1$, the expression is $(x-3/2)^2+23/4$, attained at $3/2$. For $x\le1$, put $u=1-x\ge0$ to obtain $u^2+3u+6\ge6$. The global minimum is $23/4$.$q$),
-- Trigonometry
 ('A07', 'advanced', 'trigonometry', 'special angles', 3, $q$Find $2\sin(30^\circ)+\cos(60^\circ)$.$q$, '3/2', $q$sin 30 = 1/2 and cos 60 = 1/2; the total is 3/2.$q$),
 ('A08', 'advanced', 'trigonometry', 'right triangles', 3, $q$A 10 m ladder makes a 30 degree angle with the ground. How high does it reach?$q$, '5', $q$Height is 10 sin 30 = 5.$q$),
 ('A09', 'advanced', 'trigonometry', 'identities', 3, $q$If $\sin(\theta)=3/5$ and $\theta$ is acute, find $\cos(\theta)$.$q$, '4/5', $q$Use sin squared + cos squared = 1 and the positive acute-angle root.$q$),
 ('A10', 'advanced', 'trigonometry', 'area', 3, $q$A triangle has sides 8 and 10 with included angle 30 degrees. Find its area.$q$, '20', $q$Area is (1/2)(8)(10)sin 30 = 20.$q$),
 ('A29', 'advanced', 'trigonometry', 'angle subtraction', 4, $q$Acute angles $\alpha,\beta$ satisfy $\tan\alpha=2$ and $\tan\beta=1/3$. Find $\tan(\alpha-\beta)$.$q$, '1', $q$The subtraction identity gives $(2-1/3)/(1+2/3)=1$.$q$),
 ('A30', 'advanced', 'trigonometry', 'double-angle identities', 4, $q$An angle $\theta$ is in the second quadrant and $\cos\theta=-5/13$. Find $\sin(2\theta)$.$q$, '-120/169', $q$In quadrant II the sine is positive, so $\sin\theta=12/13$. Use $\sin(2\theta)=2\sin\theta\cos\theta=-120/169$.$q$),
 ('A31', 'advanced', 'trigonometry', 'angles of elevation', 4, $q$Two points on level ground lie on the same straight line from the foot of a vertical tower and on the same side of it. The points are 40 metres apart. The nearer angle of elevation is $60^\circ$ and the farther one is $30^\circ$. Find the square of the tower height, in square metres.$q$, '1200', $q$If the nearer distance is $d$, the height is $d\sqrt3$ and also $(d+40)/\sqrt3$. Hence $3d=d+40$, so $d=20$ and the height squared is $1200$.$q$),
 ('A32', 'advanced', 'trigonometry', 'cosine rule', 4, $q$In triangle $ABC$, $AB=7$, $AC=8$ and $BC=9$. Find $\sin^2 A$.$q$, '45/49', $q$The cosine rule gives $\cos A=(49+64-81)/(2\cdot7\cdot8)=2/7$. Subtract its square from one to get $45/49$.$q$),
-- Counting and probability
 ('A12', 'advanced', 'counting and probability', 'combinations', 3, $q$How many ways can three students be selected from seven?$q$, '35', $q$The count is 7 choose 3 = 35.$q$),
 ('A13', 'advanced', 'counting and probability', 'probability', 3, $q$Two cards are drawn without replacement from a standard 52-card deck. What is the probability that both are aces?$q$, '1/221', $q$The probability is (4/52)(3/51)=1/221.$q$),
 ('O07', 'advanced', 'counting and probability', 'multiset permutations', 3, $q$How many distinct arrangements are there of the letters in LEVEL?$q$, '30', $q$There are five letters with L repeated twice and E repeated twice: 5!/(2!2!)=30.$q$),
 ('X20', 'advanced', 'counting and probability', 'circular permutations', 3, $q$In how many circular orders can six distinct people sit around a round table, if rotations count as the same order?$q$, '120', $q$Fix one person to remove rotations, then arrange the remaining five in 5!=120 ways.$q$),
 ('A14', 'advanced', 'counting and probability', 'combinations', 4, $q$How many four-letter strings from A, B, C, D, E, F have exactly two A letters?$q$, '375', $q$Choose the two A positions in 6 ways; fill the other two with any of five non-A letters: 6 times 25.$q$),
 ('A23', 'advanced', 'counting and probability', 'combinations', 4, $q$A group has five boys and six girls. How many four-person groups contain exactly two boys and two girls?$q$, '150', $q$Choose 2 of 5 boys and 2 of 6 girls: 10 times 15.$q$),
 ('X19', 'advanced', 'counting and probability', 'inclusion-exclusion', 4, $q$Five distinct objects are placed into three labelled boxes. How many distributions use every box?$q$, '150', $q$By inclusion-exclusion: 3^5-3(2^5)+3=150.$q$),
 ('A33', 'advanced', 'counting and probability', 'conditional sample spaces', 4, $q$Two fair six-sided dice are rolled. Given that at least one of them shows 4, what is the probability that their sum is at least 9?$q$, '4/11', $q$There are $6+6-1=11$ ordered outcomes with a 4. The favourable outcomes are $(4,5),(4,6),(5,4),(6,4)$, giving $4/11$.$q$),

-- Olympiad Entry
-- Number theory
 ('O01', 'olympiad_entry', 'number theory', 'modular arithmetic', 3, $q$Find the remainder when $7^{202}$ is divided by 5.$q$, '4', $q$Modulo 5, 7 is 2. Powers of 2 repeat every four steps and 202 leaves remainder 2 modulo 4.$q$),
 ('O03', 'olympiad_entry', 'number theory', 'divisors', 3, $q$How many positive divisors does 360 have?$q$, '24', $q$Factor 360=2^3 times 3^2 times 5. The divisor count is (3+1)(2+1)(1+1)=24.$q$),
 ('O16', 'olympiad_entry', 'number theory', 'modular cycles', 3, $q$Find the remainder when $2^{20}$ is divided by 7.$q$, '4', $q$Since 2^3=1 modulo 7, reduce exponent 20 modulo 3 to 2; 2^2=4.$q$),
 ('O05', 'olympiad_entry', 'number theory', 'cyclic powers', 4, $q$Find the remainder when $3^{100}+4^{100}$ is divided by 5.$q$, '2', $q$Both bases have fourth power 1 modulo 5. Since 100 is divisible by 4, the sum is 1+1.$q$),
 ('O18', 'olympiad_entry', 'number theory', 'congruences', 4, $q$How many integers from 1 through 50 satisfy both $x\equiv2\pmod7$ and $x\equiv1\pmod3$?$q$, '2', $q$The solutions are 16 and 37.$q$),
 ('X17', 'olympiad_entry', 'number theory', 'prime valuations', 4, $q$Find the largest exponent $k$ for which $2^k$ divides $100!$.$q$, '97', $q$Count multiples of powers of 2: 50+25+12+6+3+1=97.$q$),
 ('O25', 'olympiad_entry', 'number theory', 'prime exponent restrictions', 4, $q$How many positive divisors of $2^7\cdot3^5\cdot5^4$ are perfect squares?$q$, '36', $q$Each prime must occur with an even exponent. There are four choices for the power of 2, three for the power of 3 and three for the power of 5. Multiply to get $36$.$q$),
 ('O26', 'olympiad_entry', 'number theory', 'factorial valuations', 5, $q$Find the largest integer $k\ge0$ such that $12^k$ divides $\binom{100}{50}$.$q$, '1', $q$Using $v_p(n!)=\sum_{j\ge1}\lfloor n/p^j\rfloor$, the exponent of 2 in the binomial coefficient is $97-2\cdot47=3$. The exponent of 3 is $48-2\cdot22=4$. Since $12=2^2\cdot3$, the largest $k$ is $\min(\lfloor3/2\rfloor,4)=1$.$q$),
-- Combinatorics
 ('O06', 'olympiad_entry', 'combinatorics', 'combinations', 3, $q$How many four-person committees can be formed from nine people?$q$, '126', $q$Choose 4 of 9: 9!/(4!5!)=126.$q$),
 ('O09', 'olympiad_entry', 'combinatorics', 'symmetry', 3, $q$Four distinct books are placed in a row. In how many orders does book A appear before book B?$q$, '12', $q$There are 4!=24 orders, and swapping A and B pairs each order with one of the opposite kind.$q$),
 ('O10', 'olympiad_entry', 'combinatorics', 'lattice paths', 3, $q$How many shortest grid paths lead from $(0,0)$ to $(4,3)$ using only right and up steps?$q$, '35', $q$Every path chooses positions of the three up steps among seven steps: C(7,3)=35.$q$),
 ('O08', 'olympiad_entry', 'combinatorics', 'no-adjacency counting', 4, $q$How many binary strings of length 7 contain exactly three 1s, with no two 1s adjacent?$q$, '10', $q$Choose three of the five available slots after accounting for the two required separating zeros: C(5,3)=10.$q$),
 ('O19', 'olympiad_entry', 'combinatorics', 'subset parity', 4, $q$How many subsets of an eight-element set contain an even number of elements?$q$, '128', $q$Pair each subset with the subset obtained by toggling one fixed element. Exactly half of the 2^8 subsets have even size.$q$),
 ('O21', 'olympiad_entry', 'combinatorics', 'positive solutions', 4, $q$How many ordered triples of positive integers $(x,y,z)$ satisfy $x+y+z=10$?$q$, '36', $q$Set each variable to one plus a nonnegative integer. Stars and bars gives C(9,2)=36.$q$),
 ('X10', 'olympiad_entry', 'combinatorics', 'derangements', 4, $q$Four people each have one distinct hat. In how many assignments does nobody receive their own hat?$q$, '9', $q$Inclusion-exclusion gives 4!-C(4,1)3!+C(4,2)2!-C(4,3)1!+1=9.$q$),
 ('X21', 'olympiad_entry', 'combinatorics', 'catalan paths', 5, $q$A path from $(0,0)$ to $(4,4)$ uses right and up steps and never goes above $y=x$. How many such paths are there?$q$, '14', $q$The fourth Catalan number is C(8,4)-C(8,3)=70-56=14.$q$),
-- Geometry
 ('O13', 'olympiad_entry', 'geometry', 'right triangles', 3, $q$An altitude from the right angle to the hypotenuse splits the hypotenuse into lengths 4 and 9. Find the altitude.$q$, '6', $q$The altitude squared equals the product of the two segments: h^2=4(9).$q$),
 ('O15', 'olympiad_entry', 'geometry', 'heron formula', 3, $q$A triangle has side lengths 13, 14 and 15. Find its area.$q$, '84', $q$The semiperimeter is 21. Heron gives sqrt(21*8*7*6)=84.$q$),
 ('O24', 'olympiad_entry', 'geometry', 'similarity', 3, $q$Two similar triangles have side-length ratio 2:3. The smaller area is 32. Find the larger area.$q$, '72', $q$Area scales by the square of the length ratio: 32 times 9/4=72.$q$),
 ('O27', 'olympiad_entry', 'geometry', 'parallel chords', 4, $q$A circle of radius 10 has two parallel chords of lengths 16 and 12. The chords lie on opposite sides of the centre. Find the distance between their lines.$q$, '14', $q$A perpendicular from the centre bisects a chord. The two distances to the centre are $\sqrt{100-8^2}=6$ and $\sqrt{100-6^2}=8$. The lines are on opposite sides, so their distance is $14$.$q$),
 ('O28', 'olympiad_entry', 'geometry', 'centroid and area', 4, $q$Triangle $ABC$ has area $72$. Let $D$ be the midpoint of $BC$ and $E$ the midpoint of $AC$. The medians $AD$ and $BE$ meet at $G$. Find the area of triangle $BGD$.$q$, '12', $q$The base $BD$ is half of $BC$. Also $DG=DA/3$, so the perpendicular height of $G$ above $BC$ is one-third of the height of $A$. The area is $72/(2\cdot3)=12$.$q$),
 ('O29', 'olympiad_entry', 'geometry', 'angle bisectors and area', 4, $q$In triangle $ABC$, $AB=12$ and $AC=18$. The internal bisector of angle $A$ meets $BC$ at $D$. If triangle $ADC$ has area $48$, find the area of $ABC$.$q$, '80', $q$The angle-bisector theorem gives $BD:DC=12:18=2:3$. The two smaller triangles share the same height from $A$, so the area of $ADC$ is $3/5$ of the whole. The area is $48\cdot5/3=80$.$q$),
 ('O30', 'olympiad_entry', 'geometry', 'similar triangles in a trapezoid', 4, $q$In trapezoid $ABCD$, the parallel sides $AB$ and $CD$ have lengths $12$ and $20$, and their perpendicular distance is $16$. The diagonals meet at $P$. Find the area of $ABP$.$q$, '36', $q$The triangles $ABP$ and $CDP$ are similar, so their heights are in the ratio $12:20=3:5$. The heights sum to $16$, giving the height of $ABP$ as $6$. Its area is $12\cdot6/2=36$.$q$),
 ('O31', 'olympiad_entry', 'geometry', 'angle bisectors and medians', 5, $q$In triangle $ABC$, $AB=10$, $AC=14$ and $BC=12$. Let $M$ be the midpoint of $BC$ and $D$ the point where the internal angle bisector from $A$ meets $BC$. Find $AM^2-AD^2$.$q$, '7', $q$By the angle-bisector theorem, $BD=5$ and $DC=7$. The median formula gives $AM^2=(10^2+14^2)/2-6^2=112$. Stewart's theorem on $AD$ gives $AD^2=(10^2\cdot7+14^2\cdot5)/12-5\cdot7=105$. The difference is $7$.$q$),

-- Olympiad Challenge
-- Number theory
 ('X05', 'olympiad_challenge', 'number theory', 'coprimality', 4, $q$How many ordered pairs of positive integers $(x,y)$ satisfy $x+y=30$ and $\gcd(x,y)=1$?$q$, '8', $q$Since gcd(x,30-x)=gcd(x,30), count the positive integers below 30 coprime to 30: phi(30)=8.$q$),
 ('XN01', 'olympiad_challenge', 'number theory', 'modular exponent towers', 5, $q$Find the remainder when $7^{\,7^{2026}}$ is divided by $1000$.$q$, '607', $q$Modulo $1000$, $7^4\equiv1+400$ and $(1+400)^5\equiv1$, so exponents can be reduced modulo $20$. Modulo $20$, $7^4\equiv1$ and $2026\equiv2\pmod4$, giving $7^{2026}\equiv9\pmod{20}$. The required remainder is that of $7^9\equiv7(1+400)^2\equiv607\pmod{1000}$.$q$),
 ('XN02', 'olympiad_challenge', 'number theory', 'coprime factors and congruences', 5, $q$How many integers $n$ with $1\le n\le840$ satisfy $840\mid n(n+1)$?$q$, '16', $q$The factors $n,n+1$ are coprime, so each of $8,3,5,7$ must divide one of them in full. For each modulus, $n$ is independently $0$ or $-1$. The Chinese remainder theorem gives exactly one residue class modulo $840$ per choice, so all $2^4=16$ are represented in the interval.$q$),
 ('XN03', 'olympiad_challenge', 'number theory', 'quadratic congruences', 5, $q$Find the sum of all integers $n$ with $0\le n<247$ such that $247$ divides $n^2+n+1$.$q$, '492', $q$Since $247=13\cdot19$, the roots modulo $13$ are $3,9$ and the roots modulo $19$ are $7,11$. These pairs follow from factoring the corresponding quadratics modulo each prime. The Chinese remainder theorem therefore gives exactly four solutions in the interval. They pair under $n\mapsto246-n$, because replacing $n$ by $-1-n$ leaves $n^2+n+1$ unchanged. The only possible fixed point $123$ is not a root modulo $13$. The two pairs each sum to $246$.$q$),
 ('XN04', 'olympiad_challenge', 'number theory', 'gcd of exponential expressions', 5, $q$Find the remainder when $\gcd(2^{84}-1,2^{126}-1)$ is divided by $100$.$q$, '3', $q$Subtract $2^{42}(2^{84}-1)$ from $2^{126}-1$ to get $2^{42}-1$, which divides $2^{84}-1$. The gcd is therefore $2^{42}-1$. Euler's theorem gives $2^{42}\equiv4\pmod{25}$, and certainly $2^{42}\equiv0\pmod4$. Since $4$ has both residues, the required remainder is $3$.$q$),
 ('XN05', 'olympiad_challenge', 'number theory', 'prime-power congruences', 6, $q$How many integers $n$ with $0\le n<15120$ satisfy $15120\mid(n-2)(n-14)$?$q$, '96', $q$Write $t=n-2$. The factors of the modulus are $16,27,5,7$. Modulo $16$, odd $t$ fails and $t\equiv2\pmod4$ gives only two factors of 2 in $t(t-12)$. Exactly the four multiples of 4 modulo 16 work. Modulo $27$, write $t=3u$ since $t$ must be divisible by 3. Then $t(t-12)=9u(u-4)$, so $u\equiv0$ or $1\pmod3$, giving six residues for $t$ modulo 27. Modulo $5$ and $7$ the two roots $0,12$ are distinct. The Chinese remainder theorem multiplies these counts to $4\cdot6\cdot2\cdot2=96$.$q$),
 ('XN06', 'olympiad_challenge', 'number theory', 'divisor counts and gcd', 6, $q$How many positive perfect squares $n\le10000$ have exactly three positive divisors in common with $n+3600$?$q$, '35', $q$Write $n=m^2$ with $1\le m\le100$. The common divisors are the divisors of $\gcd(n,3600)=\gcd(m,60)^2$. An integer has exactly three divisors precisely when it is a prime square. Thus $\gcd(m,60)$ must be $2$, $3$ or $5$. In the three cases write $m=pk$ and count $k\le\lfloor100/p\rfloor$ coprime to $60/p$. Counting complete residue blocks and their remainders gives $8+6=14$ for $k\le50$ modulo 30, $8+6=14$ for $k\le33$ modulo 20, and $4+3=7$ for $k\le20$ modulo 12. The total is $35$.$q$),
 ('XN07', 'olympiad_challenge', 'number theory', 'complementary divisor counts', 6, $q$Let $N=2^4\cdot3^4\cdot5^4$. How many positive divisors $d$ of $N$ have exactly as many positive divisors as $N/d$?$q$, '13', $q$Write the exponents of $d$ as $2+a,2+b,2+c$ with $a,b,c\in\{-2,-1,0,1,2\}$. Equality of divisor counts means $(3+a)(3+b)(3+c)=(3-a)(3-b)(3-c)$, or $9(a+b+c)+abc=0$. Since $|abc|\le8$, this forces $a+b+c=abc=0$. The solutions are the all-zero triple and all six permutations of each of $(0,1,-1)$ and $(0,2,-2)$. Thus there are $13$ divisors.$q$),
-- Combinatorics
 ('X08', 'olympiad_challenge', 'combinatorics', 'no-adjacency counting', 4, $q$In how many ways can three positions be selected from 10 consecutive positions so that no two selected positions are adjacent?$q$, '56', $q$Removing the two mandatory gaps converts the count to C(8,3)=56.$q$),
 ('X09', 'olympiad_challenge', 'combinatorics', 'ballot paths', 5, $q$A path from $(0,0)$ to $(5,4)$ uses only right and up steps and never goes above $y=x$. How many such paths are there?$q$, '42', $q$Reflection counts invalid paths. Valid paths equal C(9,4)-C(9,3)=126-84=42.$q$),
 ('XC01', 'olympiad_challenge', 'combinatorics', 'block and gap counting', 5, $q$Six distinct boys and four distinct girls sit in a row. Two specified boys must sit together, and no two girls may sit together. How many seatings satisfy both conditions?$q$, '86400', $q$Arrange the boys with the specified pair forming a block. This gives $2\cdot5!$ orders, including the two orders within the block. Of the seven gaps around and between the six boys, the gap inside the block is forbidden. Choose four of the remaining six gaps and order the girls, giving $2\cdot5!\binom64\,4!=86400$.$q$),
 ('XC02', 'olympiad_challenge', 'combinatorics', 'complementary pairs', 5, $q$How many six-element subsets of $\{1,2,\ldots,12\}$ contain exactly one unordered pair of elements summing to $13$?$q$, '480', $q$Partition the twelve numbers into six complementary pairs. Choose one of those pairs to take in full. The other four selected elements must be singletons from four different remaining pairs. The total is $6\binom54\,2^4=480$.$q$),
 ('XC03', 'olympiad_challenge', 'combinatorics', 'relative order', 5, $q$A seven-card colour sequence has three red, two blue and two green cards. Exactly one red card lies strictly between the two blue cards, and exactly one blue card lies strictly between the two green cards. How many such colour sequences are there?$q$, '24', $q$Delete the two green cards. In the resulting five-place sequence the blue cards must be two positions apart, leaving three choices. The second condition holds precisely when one green is placed in one of the two gaps inside the blue interval and the other green in one of the four outside gaps. Each choice gives a distinct sequence, for $3\cdot2\cdot4=24$.$q$),
 ('XC04', 'olympiad_challenge', 'combinatorics', 'rotations and cyclic gaps', 6, $q$A necklace has twelve beads, four black, four blue and four white. No two black beads are adjacent around the necklace. Two arrangements are equivalent if one is a rotation of the other. Reflections are counted separately unless they coincide by rotation. How many necklaces are possible?$q$, '618', $q$Burnside's lemma applies to the twelve rotations. Any fixed string repeats a block $d$ times, where $d$ is the rotation's order and must divide four. For a labeled cycle of length $m$ with $k$ black beads, mark a starting black bead and count the $k$ positive gaps of nonblack beads. This gives $(m/k)\binom{m-k-1}{k-1}$ possible black positions. For $d=1$, the count is $105\binom84=7350$. The order-two rotation fixes $9\binom42=54$ strings, and each of the two order-four rotations fixes $3\binom21=6$. Thus the average is $(7350+54+2\cdot6)/12=618$.$q$),
 ('XC05', 'olympiad_challenge', 'combinatorics', 'fixed points and parity', 6, $q$How many permutations $\pi$ of $\{1,\ldots,8\}$ have exactly two fixed points, one odd and one even, and have $\pi(i)$ of opposite parity to $i$ at exactly four positions?$q$, '2304', $q$Choose the odd and even fixed points in $4\cdot4=16$ ways. Of the remaining three positions of each parity, exactly two go to the opposite parity, since cross-parity moves balance. The one remaining odd-to-odd move has $3\cdot2$ possibilities because its source and target must differ. The even-to-even move has the same count. Each of the two sets of opposite-parity moves has two bijections, giving $16\cdot6\cdot6\cdot2\cdot2=2304$.$q$),
 ('XC06', 'olympiad_challenge', 'combinatorics', 'cyclic selection and inclusion-exclusion', 6, $q$A regular 12-gon has labeled vertices. How many five-element sets of vertices contain neither adjacent vertices nor diametrically opposite vertices?$q$, '12', $q$First count only the adjacency restriction. A marked starting selected vertex and five positive unselected gaps give $(12/5)\binom64=36$ sets. For a specified opposite pair, removing its two vertices and their neighbours leaves two paths of three vertices, and the remaining three vertices must split $1+2$ or $2+1$ between them. There are $6$ ways per pair, hence $36$ sets with a specified pair counted over all six pairs. Two opposite pairs can coexist only if their positions on the cycle of six pairs are distance two or three apart. Each of the six distance-two choices leaves two possible fifth vertices; distance-three choices leave none. Three opposite pairs cannot fit. Inclusion-exclusion gives $36-36+12=12$.$q$),
-- Algebra
 ('X23', 'olympiad_challenge', 'algebra', 'root identities', 4, $q$If $x,y$ are the roots of $t^2-6t+2=0$, find $x^3+y^3$.$q$, '180', $q$The root sum is 6 and product is 2. Their cube sum is 6^3-3(2)(6)=180.$q$),
 ('XA01', 'olympiad_challenge', 'algebra', 'substitution and real roots', 5, $q$Find the sum of the squares of all real solutions of $(x^2-5x+5)^2=7+5x-x^2$.$q$, '21', $q$Set $t=x^2-5x+5$. The equation becomes $t^2=12-t$, so $t=3$ or $t=-4$. The quadratic defining $t$ has minimum $-5/4$, so $-4$ is impossible. For $t=3$, the two roots of $x^2-5x+2=0$ have sum $5$ and product $2$. Their squares sum to $25-4=21$.$q$),
 ('XA02', 'olympiad_challenge', 'algebra', 'polynomial interpolation', 5, $q$A monic cubic polynomial $P$ satisfies $P(1)=3$, $P(2)=5$ and $P(3)=7$. Find $P(7)$.$q$, '135', $q$The monic cubic $P(x)-(2x+1)$ vanishes at $1,2,3$, so it equals $(x-1)(x-2)(x-3)$. Evaluating gives $P(7)=15+6\cdot5\cdot4=135$.$q$),
 ('XA03', 'olympiad_challenge', 'algebra', 'sharp bounds', 5, $q$Positive real numbers $x,y$ satisfy $x+y=12$. Find the largest possible value of $x^2y$.$q$, '256', $q$The numbers $x/2,x/2,y$ have sum $12$. By AM-GM, their product is at most $4^3$, with equality when $x/2=y=4$. Multiplying by 4 gives the sharp bound $x^2y\le256$.$q$),
 ('XA04', 'olympiad_challenge', 'algebra', 'symmetric powers', 5, $q$Real numbers $a,b,c$ satisfy $a+b+c=0$, $a^2+b^2+c^2=18$ and $abc=4$. Find $a^5+b^5+c^5$.$q$, '180', $q$The pairwise product sum is $-9$ by squaring $a+b+c=0$. Thus $a,b,c$ are roots of $t^3-9t-4$, and every root $r$ satisfies $r^5=9r^3+4r^2$. The cubes sum to $9(a+b+c)+12=12$, so the fifth powers sum to $9\cdot12+4\cdot18=180$.$q$),
 ('XA05', 'olympiad_challenge', 'algebra', 'extrema under symmetric constraints', 6, $q$Real numbers $a,b,c$ satisfy $a+b+c=0$ and $a^2+b^2+c^2=24$. Find the largest possible value of $(abc)^2$.$q$, '256', $q$From the constraints, $a+b=-c$ and $ab=c^2-12$. Since $a,b$ are real, $(a-b)^2=48-3c^2\ge0$. Set $t=c^2$; then $0\le t\le16$ and $(abc)^2=t(t-12)^2$. The identity $256-t(t-12)^2=(16-t)(t-4)^2$ proves the bound. Equality is attained, for instance, at $(a,b,c)=(2,2,-4)$.$q$),
 ('XA06', 'olympiad_challenge', 'algebra', 'root differences', 6, $q$The three real roots of $P(t)=t^3-3t+1$ are $x,y,z$. Find $\displaystyle\frac1{(x-y)^2}+\frac1{(y-z)^2}+\frac1{(z-x)^2}$.$q$, '1', $q$Set $u=x-y$, $v=y-z$, $w=z-x$. Vieta gives $x+y+z=0$, $xy+yz+zx=-3$, so $u^2+v^2+w^2=3(x^2+y^2+z^2)=18$. As $u+v+w=0$, the numerator over denominator $(uvw)^2$ is $u^2v^2+v^2w^2+w^2u^2=(uv+vw+wu)^2=81$. For a simple root $r$, $P'(r)$ is the product of its two root differences, so $\prod_r P'(r)=-(uvw)^2$. Also $P'(r)=3(r-1)(r+1)$, and the product over the roots is $27P(1)P(-1)=-81$. The ratio is $1$.$q$),
 ('XA07', 'olympiad_challenge', 'algebra', 'reciprocal roots and power sums', 6, $q$Let $R$ be the set of distinct real roots of $(x^2+1)^6-18x^2(x^2+1)^4+92x^4(x^2+1)^2-120x^6=0$. Find $\displaystyle\sum_{r\in R}r^4$.$q$, '152', $q$Since $x=0$ is not a root, divide by $x^6$ and set $t=(x+1/x)^2$. The equation becomes $(t-2)(t-6)(t-10)=0$. For real nonzero $x$, $t\ge4$, so only $6,10$ are possible. For each of these values, $x+1/x=\sqrt t$ gives two reciprocal positive roots and $x+1/x=-\sqrt t$ gives their negatives. The positive pair satisfies $x^2+x^{-2}=t-2$, so its fourth powers sum to $(t-2)^2-2$. Including the negatives, the total is $2(16-2)+2(64-2)=152$.$q$);

DO $checks$
BEGIN
  IF EXISTS (
    SELECT b.code
    FROM exam_seed_blueprints b
    LEFT JOIN exam_seed_items i ON i.exam_code = b.code
    GROUP BY b.code
    HAVING count(i.code) <> 24 OR count(DISTINCT i.domain) <> 3
  ) THEN
    RAISE EXCEPTION 'Every template must contain 24 questions across three domains';
  END IF;

  IF EXISTS (
    SELECT i.exam_code, i.domain
    FROM exam_seed_items i
    JOIN exam_seed_blueprints b ON b.code = i.exam_code
    GROUP BY i.exam_code, i.domain, b.level_counts
    HAVING ARRAY[
      count(*) FILTER (WHERE i.level = 1), count(*) FILTER (WHERE i.level = 2),
      count(*) FILTER (WHERE i.level = 3), count(*) FILTER (WHERE i.level = 4),
      count(*) FILTER (WHERE i.level = 5), count(*) FILTER (WHERE i.level = 6),
      count(*) FILTER (WHERE i.level = 7)
    ]::integer[] <> b.level_counts
  ) THEN
    RAISE EXCEPTION 'An exam domain does not match its planned difficulty distribution';
  END IF;
END
$checks$;

CREATE TEMP TABLE exam_seed_levels (
  level integer PRIMARY KEY,
  difficulty_level text NOT NULL
) ON COMMIT DROP;

INSERT INTO exam_seed_levels VALUES
  (1, 'LEVEL_1_BEGINNER'),
  (2, 'LEVEL_2_ELEMENTARY'),
  (3, 'LEVEL_3_INTERMEDIATE'),
  (4, 'LEVEL_4_UPPER_INTERMEDIATE'),
  (5, 'LEVEL_5_ADVANCED'),
  (6, 'LEVEL_6_EXPERT'),
  (7, 'LEVEL_7_MASTER');

DO $save_questions$
DECLARE
  item record;
  new_id bigint;
  inserted_count integer := 0;
BEGIN
  FOR item IN
    SELECT i.*, l.difficulty_level
    FROM exam_seed_items i JOIN exam_seed_levels l USING (level)
    WHERE NOT EXISTS (SELECT 1 FROM public.exam_seed_problem_refs ref WHERE ref.code = i.code)
    ORDER BY i.code
  LOOP
    INSERT INTO public.problems (
      question_text, problem_type, difficulty_level, correct_answer, explanation,
      staff_only, order_index, xp_reward
    )
    VALUES (
      item.question, 'NUMERIC', item.difficulty_level, item.answer, item.explanation,
      TRUE, 0, 0
    )
    RETURNING id INTO new_id;

    INSERT INTO public.exam_seed_problem_refs (code, problem_id) VALUES (item.code, new_id);
    inserted_count := inserted_count + 1;
  END LOOP;

  RAISE NOTICE 'Inserted % new private exam problems', inserted_count;
END
$save_questions$;

-- Match the catalog difficulty to the difficulty stored in the prepared pools.
UPDATE public.problems p
SET difficulty_level = l.difficulty_level, updated_at = NOW()
FROM exam_seed_items i
JOIN public.exam_seed_problem_refs ref ON ref.code = i.code
JOIN exam_seed_levels l ON l.level = i.level
WHERE ref.problem_id = p.id AND p.difficulty_level IS DISTINCT FROM l.difficulty_level;

-- Pool items use the canonical seed content and a stable, private problem ID.
DO $check_privacy$
BEGIN
  IF EXISTS (
    SELECT 1
    FROM exam_seed_items i
    JOIN public.exam_seed_problem_refs ref ON ref.code = i.code
    JOIN public.problems p ON p.id = ref.problem_id
    WHERE NOT p.staff_only OR p.problem_type <> 'NUMERIC'
  ) THEN
    RAISE EXCEPTION 'A registered seed problem is no longer a private numeric problem';
  END IF;
END
$check_privacy$;

WITH pools AS (
  SELECT i.exam_code,
         jsonb_agg(jsonb_build_object(
           'domain', i.domain, 'skill', i.skill, 'difficulty', i.level,
           'problem', jsonb_build_object(
             'problemId', p.id, 'questionText', i.question,
             'questionImagePath', NULL, 'type', 'NUMERIC',
             'embedType', NULL, 'embedRef', NULL,
             'correctAnswer', i.answer, 'tolerance', NULL,
             'explanation', i.explanation, 'explanationImagePath', NULL,
             'options', '[]'::jsonb, 'points', 1
           )
         ) ORDER BY i.domain, i.level, i.code) AS pool
  FROM exam_seed_items i
  JOIN public.exam_seed_problem_refs ref ON ref.code = i.code
  JOIN public.problems p ON p.id = ref.problem_id
  GROUP BY i.exam_code
)
INSERT INTO public.exam_templates AS current_template (code, title, track, duration_minutes, question_count, pool)
SELECT b.code, b.title, b.track, b.minutes, b.question_count, p.pool
FROM exam_seed_blueprints b JOIN pools p ON p.exam_code = b.code
ON CONFLICT (code) DO UPDATE
SET title = EXCLUDED.title, track = EXCLUDED.track,
    duration_minutes = EXCLUDED.duration_minutes, question_count = EXCLUDED.question_count,
    pool = EXCLUDED.pool, updated_at = NOW()
WHERE (current_template.title, current_template.track, current_template.duration_minutes,
       current_template.question_count, current_template.pool)
      IS DISTINCT FROM
      (EXCLUDED.title, EXCLUDED.track, EXCLUDED.duration_minutes, EXCLUDED.question_count, EXCLUDED.pool);

WITH level_totals AS (
  SELECT exam_code, level, count(*) AS items
  FROM exam_seed_items
  GROUP BY exam_code, level
),
distributions AS (
  SELECT exam_code, jsonb_object_agg(level, items ORDER BY level) AS questions_by_level
  FROM level_totals
  GROUP BY exam_code
)
SELECT e.code, e.title, e.duration_minutes, e.question_count,
       jsonb_array_length(e.pool) AS pool_size, d.questions_by_level
FROM public.exam_templates e
JOIN distributions d ON d.exam_code = e.code
ORDER BY CASE e.code
  WHEN 'foundation' THEN 1 WHEN 'core' THEN 2 WHEN 'advanced' THEN 3
  WHEN 'olympiad_entry' THEN 4 WHEN 'olympiad_challenge' THEN 5
END;

COMMIT;
