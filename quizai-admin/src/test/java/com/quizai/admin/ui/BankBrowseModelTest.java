package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.BankBrowseModel;
import com.quizai.common.api.ApiModels.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BankBrowseModelTest {
    @Test void preservesUnclassifiedAndAllBanksAndCombinesFilters() {
        UUID subject=UUID.randomUUID(), topic=UUID.randomUUID();
        Question legacy=q(null,null,"EASY","Legacy"), first=q(subject,topic,"HARD","Alpha"), second=q(subject,null,"MEDIUM","Beta");
        var model=new BankBrowseModel(List.of(legacy,first,second));
        assertEquals(List.of(legacy),model.questions(null,null,"",""));
        assertEquals(List.of(first),model.questions(subject,topic,"HARD","alp"));
        assertEquals(List.of(second),model.questions(subject,null,"",""));
        assertEquals(2,model.subjectCount(subject));
        assertTrue(model.questions(subject,topic,"EASY","").isEmpty());
    }
    private Question q(UUID s,UUID t,String d,String stem) { return new Question(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),1,stem,s,t,d,"DRAFT","MANUAL",List.of()); }
}
