package com.example.clandestinely.ui.settings;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SavedLocationStore {

    private static final String PREFS = "settings";
    private static final String KEY = "saved_locations";

    public static List<SavedLocation> load(Context context) {
        List<SavedLocation> list = new ArrayList<>();
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                String id = o.optString("id", "");
                if (id.isEmpty()) id = null;
                list.add(new SavedLocation(
                        id,
                        o.getString("name"),
                        o.getDouble("lat"),
                        o.getDouble("lng")));
            }
        } catch (JSONException e) {
            // Bad data: just return whatever we managed to read.
        }
        return list;
    }

    public static void save(Context context, List<SavedLocation> list) {
        JSONArray array = new JSONArray();
        try {
            for (SavedLocation s : list) {
                JSONObject o = new JSONObject();
                o.put("name", s.name);
                o.put("lat", s.lat);
                o.put("lng", s.lng);
                o.put("id", s.id == null ? "" : s.id);
                array.put(o);
            }
        } catch (JSONException e) {
            return;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, array.toString()).apply();
    }

    /** Removes all saved locations (e.g. on sign-out, so the next user doesn't see them). */
    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply();
    }
}
