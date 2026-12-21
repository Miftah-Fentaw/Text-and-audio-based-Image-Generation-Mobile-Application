package media.mint.app.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import media.mint.app.R;
import media.mint.app.data.api.ApiClient;
import media.mint.app.data.api.ApiErrors;
import media.mint.app.data.api.Mappers;
import media.mint.app.data.model.ApiDtos;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.repository.ContentRepository;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.util.Dates;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * The library as the server keeps it. A copy stays on the phone, per user, so screens fill at
 * once and work offline; {@link #sync} brings it up to date. Changes show at once and are sent
 * to the server; one it refuses is undone and reported through {@link #getProblem()}.
 */
public class RemoteLibraryRepository implements LibraryRepository {

    private static final String SAVED_IDEAS = "saved_ideas";
    private static final String CREATIONS = "creations";
    private static final String FAVORITES = "favorites";
    /** Deleted on the phone, not yet on the server: sent again at the next sync */
    private static final String REMOVING = "removing";
    private static final int PAGE_SIZE = 100;
    /** 5000 images: enough for anyone, and a stop if the server keeps handing out pages */
    private static final int MAX_PAGES = 50;

    private final Context context;
    private final ContentRepository content;
    private final Gson gson = new Gson();

    @Nullable
    private String userId;
    @Nullable
    private SharedPreferences preferences;
    private Set<String> savedIdeaIds = new LinkedHashSet<>();
    private Set<String> favoriteIds = new LinkedHashSet<>();
    private Set<String> removing = new LinkedHashSet<>();
    /** Ends syncs that started before the user changed or another sync began */
    private int syncRound;
    /** Everyone waiting for a sync; told how the latest one went */
    private final List<Result> waiting = new ArrayList<>();

    private final MutableLiveData<List<Idea>> savedIdeas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<HistoryItem>> creations = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Set<String>> favorites = new MutableLiveData<>(new LinkedHashSet<>());
    private final MutableLiveData<String> problem = new MutableLiveData<>();

    public RemoteLibraryRepository(Context context, ContentRepository content) {
        this.context = context.getApplicationContext();
        this.content = content;
        // Saved ideas are shown from the content, so they follow it when it changes
        content.observe().observeForever(newContent -> publishSavedIdeas());
    }

    @Override
    public void open(String newUserId) {
        if (newUserId.equals(userId)) {
            return;
        }
        syncRound++;
        finishSync(null);
        userId = newUserId;
        preferences = context.getSharedPreferences(fileOf(newUserId), Context.MODE_PRIVATE);
        Type idSet = new TypeToken<LinkedHashSet<String>>() { }.getType();
        savedIdeaIds = read(SAVED_IDEAS, idSet, new LinkedHashSet<>());
        favoriteIds = read(FAVORITES, idSet, new LinkedHashSet<>());
        removing = read(REMOVING, idSet, new LinkedHashSet<>());
        creations.setValue(read(CREATIONS, new TypeToken<ArrayList<HistoryItem>>() { }.getType(), new ArrayList<>()));
        favorites.setValue(new LinkedHashSet<>(favoriteIds));
        publishSavedIdeas();
    }

    @Override
    public void forget(String forgottenUserId) {
        context.deleteSharedPreferences(fileOf(forgottenUserId));
        if (!forgottenUserId.equals(userId)) {
            return;
        }
        syncRound++;
        finishSync(null);
        userId = null;
        preferences = null;
        savedIdeaIds = new LinkedHashSet<>();
        favoriteIds = new LinkedHashSet<>();
        removing = new LinkedHashSet<>();
        creations.setValue(new ArrayList<>());
        favorites.setValue(new LinkedHashSet<>());
        savedIdeas.setValue(new ArrayList<>());
    }

    @Override
    public LiveData<String> getProblem() {
        return problem;
    }

    @Override
    public void problemShown() {
        problem.setValue(null);
    }

    // Loading

    @Override
    public void sync(@Nullable Result result) {
        if (userId == null) {
            if (result != null) {
                result.onSuccess();
            }
            return;
        }
        if (result != null) {
            waiting.add(result);
        }
        // A sync that is already running is overtaken; its callers hear how this one goes
        int round = ++syncRound;
        for (String id : new ArrayList<>(removing)) {
            sendRemoval(id);
        }
        loadHistory(round, null, new ArrayList<>(), 0);
    }

    /** @param error null when the sync went well */
    private void finishSync(@Nullable String error) {
        List<Result> told = new ArrayList<>(waiting);
        waiting.clear();
        for (Result result : told) {
            if (error == null) {
                result.onSuccess();
            } else {
                result.onError(error);
            }
        }
    }

    private void loadHistory(int round, @Nullable String cursor, List<HistoryItem> loaded, int page) {
        ApiClient.service().getHistory("completed", PAGE_SIZE, cursor).enqueue(new Callback<ApiDtos.GenerationPage>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.GenerationPage> call,
                                   @NonNull Response<ApiDtos.GenerationPage> response) {
                if (round != syncRound) {
                    return;
                }
                ApiDtos.GenerationPage body = response.body();
                if (!response.isSuccessful() || body == null) {
                    finishSync(ApiErrors.describe(response));
                    return;
                }
                loaded.addAll(Mappers.toItems(body.items));
                if (body.nextCursor != null && page + 1 < MAX_PAGES) {
                    loadHistory(round, body.nextCursor, loaded, page + 1);
                } else {
                    List<HistoryItem> kept = new ArrayList<>();
                    for (HistoryItem item : loaded) {
                        if (!removing.contains(item.getId())) {
                            kept.add(item);
                        }
                    }
                    storeCreations(kept);
                    loadIds(round);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.GenerationPage> call, @NonNull Throwable t) {
                if (round == syncRound) {
                    finishSync(ApiErrors.describe(t));
                }
            }
        });
    }

    /** Hearts, then saved ideas. */
    private void loadIds(int round) {
        ApiClient.service().getFavorites().enqueue(new IdsAnswer(round, ids -> {
            favoriteIds = new LinkedHashSet<>(ids);
            favoriteIds.removeAll(removing);
            write(FAVORITES, favoriteIds);
            favorites.setValue(new LinkedHashSet<>(favoriteIds));
            ApiClient.service().getSavedIdeas().enqueue(new IdsAnswer(round, saved -> {
                savedIdeaIds = new LinkedHashSet<>(saved);
                write(SAVED_IDEAS, savedIdeaIds);
                publishSavedIdeas();
                finishSync(null);
            }));
        }));
    }

    private interface IdsReceiver {
        void onIds(List<String> ids);
    }

    private class IdsAnswer implements Callback<ApiDtos.Ids> {

        private final int round;
        private final IdsReceiver receiver;

        IdsAnswer(int round, IdsReceiver receiver) {
            this.round = round;
            this.receiver = receiver;
        }

        @Override
        public void onResponse(@NonNull Call<ApiDtos.Ids> call, @NonNull Response<ApiDtos.Ids> response) {
            if (round != syncRound) {
                return;
            }
            if (!response.isSuccessful() || response.body() == null) {
                finishSync(ApiErrors.describe(response));
                return;
            }
            List<String> ids = response.body().ids;
            receiver.onIds(ids != null ? ids : new ArrayList<>());
        }

        @Override
        public void onFailure(@NonNull Call<ApiDtos.Ids> call, @NonNull Throwable t) {
            if (round == syncRound) {
                finishSync(ApiErrors.describe(t));
            }
        }
    }

    private static void fail(@Nullable Result result, String message) {
        if (result != null) {
            result.onError(message);
        }
    }

    // Saved ideas

    @Override
    public LiveData<List<Idea>> getSavedIdeas() {
        return savedIdeas;
    }

    @Override
    public void toggleSavedIdea(String ideaId) {
        if (userId == null) {
            return;
        }
        boolean save = !savedIdeaIds.contains(ideaId);
        setSaved(ideaId, save);
        Call<Void> call = save ? ApiClient.service().saveIdea(ideaId) : ApiClient.service().forgetIdea(ideaId);
        String owner = userId;
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!response.isSuccessful() && owner.equals(userId)) {
                    setSaved(ideaId, !save);
                    report(ApiErrors.describe(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (owner.equals(userId)) {
                    setSaved(ideaId, !save);
                    report(ApiErrors.describe(t));
                }
            }
        });
    }

    private void setSaved(String ideaId, boolean saved) {
        if (saved) {
            savedIdeaIds.add(ideaId);
        } else {
            savedIdeaIds.remove(ideaId);
        }
        write(SAVED_IDEAS, savedIdeaIds);
        publishSavedIdeas();
    }

    // Images

    @Override
    public LiveData<List<HistoryItem>> getCreations() {
        return creations;
    }

    @Override
    public void saveCreations(List<HistoryItem> newCreations) {
        Map<String, HistoryItem> byId = new LinkedHashMap<>();
        for (HistoryItem item : current()) {
            byId.put(item.getId(), item);
        }
        for (HistoryItem item : newCreations) {
            if (!removing.contains(item.getId())) {
                byId.put(item.getId(), item);
            }
        }
        storeCreations(byId.values());
    }

    @Override
    public void removeCreation(String id) {
        if (userId == null) {
            return;
        }
        removing.add(id);
        write(REMOVING, removing);
        if (favoriteIds.remove(id)) {
            write(FAVORITES, favoriteIds);
            favorites.setValue(new LinkedHashSet<>(favoriteIds));
        }
        List<HistoryItem> remaining = new ArrayList<>(current());
        remaining.removeIf(item -> item.getId().equals(id));
        storeCreations(remaining);
        sendRemoval(id);
    }

    private void sendRemoval(String id) {
        String owner = userId;
        ApiClient.service().deleteGeneration(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                // 404: already gone
                if ((response.isSuccessful() || response.code() == 404) && owner != null && owner.equals(userId)) {
                    removing.remove(id);
                    write(REMOVING, removing);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                // Offline: stays in the list and is sent again at the next sync
            }
        });
    }

    @Override
    public void clearCreations(@Nullable Result result) {
        String owner = userId;
        ApiClient.service().clearHistory().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (owner == null || !owner.equals(userId)) {
                    return;
                }
                if (!response.isSuccessful()) {
                    fail(result, ApiErrors.describe(response));
                    return;
                }
                for (HistoryItem item : current()) {
                    favoriteIds.remove(item.getId());
                }
                removing.clear();
                write(REMOVING, removing);
                write(FAVORITES, favoriteIds);
                favorites.setValue(new LinkedHashSet<>(favoriteIds));
                storeCreations(new ArrayList<>());
                if (result != null) {
                    result.onSuccess();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                fail(result, ApiErrors.describe(t));
            }
        });
    }

    @Override
    public void setShared(String id, boolean shared, @Nullable Result result) {
        HistoryItem before = find(id);
        if (before == null) {
            fail(result, ApiErrors.text(R.string.error_no_image));
            return;
        }
        replace(before.withPublic(shared));
        String owner = userId;
        ApiClient.service().setVisibility(id, new ApiDtos.Visibility(shared)).enqueue(new Callback<ApiDtos.Generation>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.Generation> call,
                                   @NonNull Response<ApiDtos.Generation> response) {
                if (owner == null || !owner.equals(userId)) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    undo(ApiErrors.describe(response));
                    return;
                }
                replace(Mappers.toItem(response.body()));
                if (result != null) {
                    result.onSuccess();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.Generation> call, @NonNull Throwable t) {
                if (owner != null && owner.equals(userId)) {
                    undo(ApiErrors.describe(t));
                }
            }

            private void undo(String message) {
                HistoryItem now = find(id);
                if (now != null) {
                    replace(now.withPublic(before.isPublic()));
                }
                fail(result, message);
            }
        });
    }

    // Hearts

    @Override
    public LiveData<Set<String>> getFavorites() {
        return favorites;
    }

    @Override
    public void toggleFavorite(String id) {
        if (userId == null) {
            return;
        }
        boolean add = !favoriteIds.contains(id);
        setFavorite(id, add);
        Call<ApiDtos.Favorite> call = add ? ApiClient.service().addFavorite(id) : ApiClient.service().removeFavorite(id);
        String owner = userId;
        call.enqueue(new Callback<ApiDtos.Favorite>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.Favorite> call, @NonNull Response<ApiDtos.Favorite> response) {
                if (!owner.equals(userId)) {
                    return;
                }
                ApiDtos.Favorite body = response.body();
                if (!response.isSuccessful() || body == null) {
                    setFavorite(id, !add);
                    report(ApiErrors.describe(response));
                    return;
                }
                HistoryItem mine = find(id);
                if (mine != null) {
                    replace(mine.withFavoriteCount(body.favoriteCount));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.Favorite> call, @NonNull Throwable t) {
                if (owner.equals(userId)) {
                    setFavorite(id, !add);
                    report(ApiErrors.describe(t));
                }
            }
        });
    }

    private void setFavorite(String id, boolean favorite) {
        boolean changed = favorite ? favoriteIds.add(id) : favoriteIds.remove(id);
        if (!changed) {
            return;
        }
        write(FAVORITES, favoriteIds);
        favorites.setValue(new LinkedHashSet<>(favoriteIds));
        HistoryItem mine = find(id);
        if (mine != null) {
            replace(mine.withFavoriteCount(mine.getFavoriteCount() + (favorite ? 1 : -1)));
        }
    }

    // The copy on the phone

    private List<HistoryItem> current() {
        List<HistoryItem> list = creations.getValue();
        return list != null ? list : new ArrayList<>();
    }

    @Nullable
    private HistoryItem find(String id) {
        for (HistoryItem item : current()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    private void replace(HistoryItem changed) {
        List<HistoryItem> list = new ArrayList<>(current());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(changed.getId())) {
                list.set(i, changed);
                storeCreations(list);
                return;
            }
        }
    }

    private void storeCreations(Collection<HistoryItem> items) {
        List<HistoryItem> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> Long.compare(Dates.parse(b.getCreatedAt()), Dates.parse(a.getCreatedAt())));
        write(CREATIONS, sorted);
        creations.setValue(sorted);
    }

    private void publishSavedIdeas() {
        List<Idea> saved = new ArrayList<>();
        for (String id : savedIdeaIds) {
            Idea idea = content.getContent().findIdea(id);
            if (idea != null) {
                saved.add(idea);
            }
        }
        savedIdeas.setValue(saved);
    }

    private void report(String message) {
        problem.setValue(message);
    }

    private <T> T read(String key, Type type, T fallback) {
        if (preferences == null) {
            return fallback;
        }
        try {
            String json = preferences.getString(key, null);
            T value = json != null ? gson.fromJson(json, type) : null;
            return value != null ? value : fallback;
        } catch (JsonParseException e) {
            // A copy from an older version of the app: the next sync replaces it
            return fallback;
        }
    }

    private void write(String key, Object value) {
        if (preferences != null) {
            preferences.edit().putString(key, gson.toJson(value)).apply();
        }
    }

    private static String fileOf(String id) {
        return "library_" + id;
    }
}
