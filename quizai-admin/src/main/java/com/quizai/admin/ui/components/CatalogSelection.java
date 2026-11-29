package com.quizai.admin.ui.components;

import com.quizai.common.api.ApiModels.CatalogItem;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.text.Normalizer;
import java.util.*;

/** Shared catalog controls; callbacks keep all asynchronous REST work in the owning controller. */
public final class CatalogSelection extends VBox {
    public final ComboBox<CatalogItem> subject=new ComboBox<>(),topic=new ComboBox<>();
    public CatalogSelection(List<CatalogItem> subjects) {
        super(8);subject.getItems().setAll(subjects);subject.setPromptText("Môn học *");topic.setPromptText("Chương / chuyên đề *");
        subject.setMaxWidth(Double.MAX_VALUE);topic.setMaxWidth(Double.MAX_VALUE);
        StringConverter<CatalogItem> converter=new StringConverter<>(){public String toString(CatalogItem c){return c==null?"":c.name();}public CatalogItem fromString(String s){return null;}};
        subject.setConverter(converter);topic.setConverter(converter);getChildren().addAll(new Label("Môn học"),subject,new Label("Chương / chuyên đề"),topic);
    }
    public static String code(String name) {
        String result=Normalizer.normalize(name,Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+","_").replaceAll("^_|_$","");
        return result.isEmpty()?"CATALOG":result.substring(0,Math.min(result.length(),60));
    }
}
