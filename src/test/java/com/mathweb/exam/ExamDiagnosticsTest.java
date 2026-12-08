package com.mathweb.exam;
import com.mathweb.enums.ProblemType;
import com.mathweb.homework.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.stream.*;
import static org.assertj.core.api.Assertions.*;
class ExamDiagnosticsTest {
    static ExamQuestion question(long id,String domain,int level) {
        return new ExamQuestion(domain,"foundations",level,new HomeworkQuestion(id,"2+2",null,ProblemType.NUMERIC,null,null,"4",null,"",null,List.of()));
    }
    @Test void higherDifficultySuccessProducesHigherAbilityAndMissingDoesNotBecomeWrongEvidence() {
        var easy=LongStream.range(1,13).mapToObj(i->question(i,"algebra",2)).toList();
        var hard=LongStream.range(1,13).mapToObj(i->question(i,"algebra",6)).toList();
        var answers=LongStream.range(1,13).mapToObj(i->new HomeworkAnswer(i,null,"4")).toList();
        var e=ExamDiagnostics.evaluate(easy,answers).domains().getFirst();
        var h=ExamDiagnostics.evaluate(hard,answers).domains().getFirst();
        assertThat(h.level()).isGreaterThan(e.level());
        var missing=ExamDiagnostics.evaluate(hard,List.of());
        assertThat(missing.percent()).isZero();
        assertThat(missing.domains().getFirst().answered()).isZero();
        assertThat(missing.domains().getFirst().evidence()).isEqualTo("LIMITED");
        assertThat(missing.domains().getFirst().level()).isEqualTo(4);
    }
    @Test void uncertaintyNarrowsWithEvidenceAndSeparatesDomains() {
        var pool=LongStream.range(1,25).mapToObj(i->question(i,i<=12?"algebra":"geometry",4)).toList();
        var answers=pool.stream().map(q->new HomeworkAnswer(q.problem().problemId(),null,q.domain().equals("algebra")?"4":"0")).toList();
        var report=ExamDiagnostics.evaluate(pool,answers);
        assertThat(report.percent()).isEqualTo(50);
        assertThat(report.domains().get(0).lower()).isGreaterThan(report.domains().get(1).upper());
        var one=ExamDiagnostics.evaluate(pool,List.of(answers.getFirst())).domains().getFirst();
        var many=report.domains().getFirst();
        assertThat(many.upper()-many.lower()).isLessThan(one.upper()-one.lower());
    }
    @Test void selectionBalancesDomainsPersonalizesAndPrefersFreshQuestions() {
        var pool=new ArrayList<ExamQuestion>();
        for(long i=1;i<=7;i++) { pool.add(question(i,"algebra",(int)i)); pool.add(question(i+7,"geometry",(int)i)); }
        var selected=ExamDiagnostics.select(pool,6,"SCHOOL",Map.of("algebra",6.0,"geometry",2.0),Set.of(6L));
        assertThat(selected).hasSize(6);
        assertThat(selected.stream().map(q->q.problem().problemId()).distinct().count()).isEqualTo(6);
        assertThat(selected.stream().filter(q->q.domain().equals("algebra")).count()).isEqualTo(3);
        assertThat(selected.stream().filter(q->q.domain().equals("algebra")).map(ExamQuestion::difficulty)).contains(5,7).doesNotContain(6);
        assertThat(selected.stream().filter(q->q.domain().equals("geometry")).map(ExamQuestion::difficulty)).containsExactlyInAnyOrder(1,2,3);
    }
    @Test void firstAssessmentSamplesEasyAndHardQuestionsPerDomain() {
        var pool=new ArrayList<ExamQuestion>();
        for(long i=1;i<=7;i++) { pool.add(question(i,"algebra",(int)i)); pool.add(question(i+7,"geometry",(int)i)); }
        var selected=ExamDiagnostics.select(pool,8,"SCHOOL",Map.of(),Set.of());
        for(String domain:List.of("algebra","geometry")) {
            var difficulties=selected.stream().filter(q->q.domain().equals(domain)).map(ExamQuestion::difficulty).toList();
            assertThat(difficulties).contains(1,2,4,5);
        }
    }
}
