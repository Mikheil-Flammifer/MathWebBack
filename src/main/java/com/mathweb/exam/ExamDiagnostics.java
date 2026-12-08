package com.mathweb.exam;

import com.mathweb.enums.ProblemType;
import com.mathweb.homework.*;
import java.util.*;

/** Versioned exploratory estimates; teacher-authored difficulties are not calibrated norms. */
public final class ExamDiagnostics {
    private ExamDiagnostics() { }
    public record Topic(String name, int presented, int answered, int correct, double level,
                        double lower, double upper, String evidence, String nextStep) { }
    public record Report(String model, int total, int answered, int correct, double percent,
                         List<Topic> domains, List<Topic> skills) { }
    public static Report evaluate(List<ExamQuestion> questions, List<HomeworkAnswer> answers) {
        Map<Long, HomeworkAnswer> byId = new HashMap<>();
        answers.forEach(a -> byId.put(a.problemId(), a));
        int correct = (int) questions.stream().filter(q -> correct(q, byId.get(q.problem().problemId()))).count();
        int answered = (int) questions.stream().filter(q -> byId.containsKey(q.problem().problemId())).count();
        return new Report("diagnostic-grid-v1", questions.size(), answered, correct,
                round(100.0 * correct / questions.size()), topics(questions, byId, false), topics(questions, byId, true));
    }
    private static boolean correct(ExamQuestion q, HomeworkAnswer a) {
        return a != null && HomeworkGrader.grade(List.of(q.problem()), List.of(a)).getFirst().correct();
    }
    private static List<Topic> topics(List<ExamQuestion> questions, Map<Long, HomeworkAnswer> answers, boolean skills) {
        Map<String,List<ExamQuestion>> groups = new TreeMap<>();
        for (var q : questions) groups.computeIfAbsent(skills ? q.domain() + " / " + q.skill() : q.domain(), k -> new ArrayList<>()).add(q);
        return groups.entrySet().stream().map(e -> estimate(e.getKey(), e.getValue(), answers)).toList();
    }
    private static Topic estimate(String name, List<ExamQuestion> items, Map<Long,HomeworkAnswer> answers) {
        var observed = items.stream().filter(q -> answers.containsKey(q.problem().problemId())).toList();
        int correct = (int) observed.stream().filter(q -> correct(q, answers.get(q.problem().problemId()))).count();
        // Posterior over a fixed shared 1..7 difficulty scale. MC guessing is explicitly modeled.
        double[] weights = new double[121];
        double total = 0;
        for (int i=0;i<weights.length;i++) {
            double theta = 1 + i * .05;
            double log = -.5 * Math.pow((theta - 4) / 2, 2);
            for (var q : observed) {
                double guess = q.problem().type() == ProblemType.MULTIPLE_CHOICE ? 1.0/q.problem().options().size() : 0;
                double p = guess + (1-guess) / (1 + Math.exp(-(theta - q.difficulty())));
                log += Math.log(correct(q, answers.get(q.problem().problemId())) ? p : 1-p);
            }
            total += weights[i] = Math.exp(log);
        }
        double mean=0, cumulative=0, lower=1, upper=7;
        boolean lowerSet=false;
        for (int i=0;i<weights.length;i++) {
            double theta=1+i*.05, p=weights[i]/total;
            mean += theta*p; cumulative += p;
            if (!lowerSet && cumulative>=.05) { lower=theta; lowerSet=true; }
            if (cumulative>=.95) { upper=theta; break; }
        }
        // Compute full posterior mean (including upper tail).
        mean=0;
        for(int i=0;i<weights.length;i++) mean+=(1+i*.05)*weights[i]/total;
        String evidence = observed.size()<4 ? "LIMITED" : upper-lower>3 ? "DEVELOPING" : "MODERATE";
        String next = observed.size()<4 ? "Collect more evidence before choosing a level."
                : mean<3 ? "Revisit foundations, then check understanding with fresh questions."
                : mean<5 ? "Practice multi-step applications and explain each step."
                : "Explore harder problems and assess written reasoning with your teacher.";
        return new Topic(name,items.size(),observed.size(),correct,round(mean),round(lower),round(upper),evidence,next);
    }
    private static double round(double n) { return Math.round(n*100)/100.0; }

    /** Domain-balanced selection personalized to prior ability, favoring unseen items. */
    public static List<ExamQuestion> select(List<ExamQuestion> pool, int count, String track,
                                            Map<String,Double> levels, Set<Long> seen) {
        Map<String,List<ExamQuestion>> groups = new TreeMap<>();
        for (var q:pool) groups.computeIfAbsent(q.domain(), k->new ArrayList<>()).add(q);
        groups.values().forEach(Collections::shuffle);
        int[] spread={-2,-1,1,2,0};
        List<ExamQuestion> selected=new ArrayList<>();
        for(int round=0;selected.size()<count;round++) {
            for(var entry:groups.entrySet()) {
                var group=entry.getValue();
                if(group.isEmpty() || selected.size()>=count) continue;
                double target=levels.getOrDefault(entry.getKey(),track.equals("OLYMPIAD") ? 5.0 : 3.0);
                double desired=Math.max(1,Math.min(7,target+spread[round%spread.length]));
                var next=group.stream().min(Comparator.comparingDouble(q -> Math.abs(q.difficulty()-desired)
                        + (seen.contains(q.problem().problemId()) ? 10 : 0))).orElseThrow();
                selected.add(next); group.remove(next);
            }
        }
        Collections.shuffle(selected);
        return selected;
    }
}
