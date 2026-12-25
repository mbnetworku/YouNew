package com.liskovsoft.youtubeapi.videoinfo.models;

import com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPath;
import com.liskovsoft.googlecommon.common.models.V2.TextItem;

public class TranslationLanguage {
    @JsonPath("$.languageCode")
    private String mLanguageCode;

    @JsonPath("$.languageName")
    private TextItem mLanguageName;

    private String mSavedName; // YouNew: the name if this language comes from the saved list

    /** YouNew: a language from the saved list (see VideoInfoService). */
    public static TranslationLanguage from(String code, String name) {
        TranslationLanguage language = new TranslationLanguage();
        language.mLanguageCode = code;
        language.mSavedName = name;
        return language;
    }

    public String getLanguageCode() {
        return mLanguageCode;
    }

    public String getLanguageName() {
        return mLanguageName != null ? mLanguageName.toString() : mSavedName;
    }
}
