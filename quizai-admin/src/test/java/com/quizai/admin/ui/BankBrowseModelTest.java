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
    @Test void globalSearchCombinesCatalogAndDifficultyWithoutLeakingOtherScopes() {
        UUID s=UUID.randomUUID(), t=UUID.randomUUID(), other=UUID.randomUUID();
        Question a=q(s,t,"MEDIUM","Alpha"), b=q(s,t,"HARD","Beta"), c=q(other,null,"MEDIUM","Gamma"), u=q(null,null,"EASY","Legacy");
        var model=new BankBrowseModel(List.of(a,b,c,u));
        var catalog=List.of(new CatalogItem(s,"S","Toán học",null), new CatalogItem(t,"T","Đạo hàm",s));
        assertEquals(List.of(a),model.filtered(null,null,false,"MEDIUM","đạo",catalog));
        assertEquals(List.of(a,b),model.filtered(s,null,false,"","toán",catalog));
        assertEquals(List.of(c,u),model.filtered(null,null,true,"","",catalog));
        assertEquals(4,model.filtered(null,null,false,"","",catalog).size());
        assertTrue(model.filtered(other,null,false,"","đạo",catalog).isEmpty());
    }
    private Question q(UUID s,UUID t,String d,String stem) { return new Question(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),1,stem,s,t,d,"DRAFT","MANUAL",List.of()); }
}
