package media.mint.app.data.local;

import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** SharedPreferences without a phone, for tests. */
public class MemoryPreferences implements SharedPreferences {

    private final Map<String, Object> values = new HashMap<>();

    @SuppressWarnings("unchecked")
    private <T> T get(String key, T fallback) {
        return values.containsKey(key) ? (T) values.get(key) : fallback;
    }

    @Override
    public Map<String, ?> getAll() {
        return values;
    }

    @Override
    public String getString(String key, String fallback) {
        return get(key, fallback);
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> fallback) {
        return get(key, fallback);
    }

    @Override
    public int getInt(String key, int fallback) {
        return get(key, fallback);
    }

    @Override
    public long getLong(String key, long fallback) {
        return get(key, fallback);
    }

    @Override
    public float getFloat(String key, float fallback) {
        return get(key, fallback);
    }

    @Override
    public boolean getBoolean(String key, boolean fallback) {
        return get(key, fallback);
    }

    @Override
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    @Override
    public Editor edit() {
        return new MemoryEditor();
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }

    /** Writes straight away. */
    private class MemoryEditor implements Editor {

        private Editor put(String key, Object value) {
            values.put(key, value);
            return this;
        }

        @Override
        public Editor putString(String key, String value) {
            return put(key, value);
        }

        @Override
        public Editor putStringSet(String key, Set<String> value) {
            return put(key, value);
        }

        @Override
        public Editor putInt(String key, int value) {
            return put(key, value);
        }

        @Override
        public Editor putLong(String key, long value) {
            return put(key, value);
        }

        @Override
        public Editor putFloat(String key, float value) {
            return put(key, value);
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            return put(key, value);
        }

        @Override
        public Editor remove(String key) {
            values.remove(key);
            return this;
        }

        @Override
        public Editor clear() {
            values.clear();
            return this;
        }

        @Override
        public boolean commit() {
            return true;
        }

        @Override
        public void apply() {
        }
    }
}
