package io.github.mirancz.libreinfo.settings;

import android.content.Context;

public class PreferenceFile {

    private final String preferencesName;
    private PreferencesHolder holder = null;

    public PreferenceFile(String preferencesName) {
        this.preferencesName = preferencesName;
    }


    public void init(Context context) {
        if (holder != null) {
            throw new IllegalStateException("'"+preferencesName+"' was already initialized!");
        }

        var preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
        holder = new PreferencesHolder(preferences);
    }

    public PreferencesHolder get() {
        if (holder == null) throw new IllegalStateException("Preferences for '"+preferencesName+"' not initialized!");
        return holder;
    }


}
