package id.djawa.hrdtools.domain

import org.junit.Assert.*
import org.junit.Test

class ScoringTest {
    @Test fun mbtiProducesFourLetters(){val a=List(QuestionBank.mbti.size){7};val r=Scoring.mbti(QuestionBank.mbti,a);assertEquals(4,r.type.length);assertTrue(r.percentages.values.all{it in 50..100})}
    @Test fun discNormalizes(){val r=Scoring.disc(QuestionBank.disc,List(QuestionBank.disc.size){5});assertTrue(r.percentages.values.all{it==100})}
    @Test fun iqPerfectIsOneHundred(){val a=QuestionBank.iq.map{it.correctIndex};assertEquals(100,Scoring.iq(QuestionBank.iq,a).first)}
    @Test fun typingCountsPerfectAccuracy(){val r=Scoring.typing("hello world","hello world",60);assertEquals(100.0,r.accuracy,0.01);assertEquals(0,r.errors);assertTrue(r.netWpm>0)}
    @Test fun typingNeverNegative(){val r=Scoring.typing("abcdefgh","zzzzzzzz",30);assertTrue(r.netWpm>=0)}
    @Test fun reverseScoringChangesDirection(){
        val questions = listOf(
            ScaleQuestion(1,"EI","EI",true,true),
            ScaleQuestion(2,"SN","SN",true,false),
            ScaleQuestion(3,"TF","TF",true,false),
            ScaleQuestion(4,"JP","JP",true,false)
        )
        val result = Scoring.mbti(questions,listOf(7,7,7,7))
        assertTrue(result.type.startsWith("I"))
    }

    @Test fun unfinishedReferenceIsNotCountedAsTypingError(){
        val r=Scoring.typing("hello world from sinergi","hello",60)
        assertEquals(0,r.errors)
        assertEquals(100.0,r.accuracy,0.01)
        assertTrue(r.netWpm>0)
    }
}
