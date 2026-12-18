package com.project.imagegeneration.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.api.ApiErrors;
import com.project.imagegeneration.data.api.Mappers;
import com.project.imagegeneration.data.model.ApiDtos;
import com.project.imagegeneration.domain.model.ActivityPage;
import com.project.imagegeneration.domain.model.Creator;
import com.project.imagegeneration.domain.model.FeedPage;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.domain.model.ReportedImage;
import com.project.imagegeneration.domain.repository.FeedRepository;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Explore, from the server's /api/feed. */
public class RemoteFeedRepository implements FeedRepository {

    private static final int PAGE_SIZE = 30;
    private static final int REMEMBERED = 300;

    /** Recently loaded images, so one opens at once; the oldest are dropped */
    private final Map<String, PublicImage> recent = new LinkedHashMap<String, PublicImage>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, PublicImage> eldest) {
            return size() > REMEMBERED;
        }
    };

    @Override
    public void getFeed(Sort sort, @Nullable String query, @Nullable String userId, @Nullable String cursor,
                        ImageRepository.Callback<FeedPage> callback) {
        String words = query != null && !query.trim().isEmpty() ? query.trim() : null;
        ApiClient.service().getFeed(sort.value, words, userId, PAGE_SIZE, cursor)
                .enqueue(new Answer<ApiDtos.FeedPage, FeedPage>(callback) {
                    @Override
                    FeedPage map(ApiDtos.FeedPage body) {
                        FeedPage page = new FeedPage(Mappers.toPublicImages(body.items), body.nextCursor);
                        for (PublicImage image : page.getItems()) {
                            recent.put(image.getId(), image);
                        }
                        return page;
                    }
                });
    }

    @Override
    public void getImage(String id, ImageRepository.Callback<PublicImage> callback) {
        ApiClient.service().getPublicImage(id).enqueue(new Answer<ApiDtos.PublicImage, PublicImage>(callback) {
            @Override
            PublicImage map(ApiDtos.PublicImage body) {
                PublicImage image = Mappers.toPublicImage(body);
                recent.put(image.getId(), image);
                return image;
            }
        });
    }

    @Nullable
    @Override
    public PublicImage peek(String id) {
        return recent.get(id);
    }

    @Override
    public void getCreator(String userId, ImageRepository.Callback<Creator> callback) {
        ApiClient.service().getProfile(userId).enqueue(new Answer<ApiDtos.Profile, Creator>(callback) {
            @Override
            Creator map(ApiDtos.Profile body) {
                return Mappers.toCreator(body);
            }
        });
    }

    @Override
    public void report(String id, String reason, ImageRepository.Callback<Void> callback) {
        ApiClient.service().report(id, new ApiDtos.Report(reason)).enqueue(new Done(callback));
    }

    @Override
    public void getReported(ImageRepository.Callback<List<ReportedImage>> callback) {
        ApiClient.service().getReported().enqueue(new Answer<ApiDtos.ReportedList, List<ReportedImage>>(callback) {
            @Override
            List<ReportedImage> map(ApiDtos.ReportedList body) {
                List<ReportedImage> reported = Mappers.toReported(body);
                for (ReportedImage item : reported) {
                    recent.put(item.getImage().getId(), item.getImage());
                }
                return reported;
            }
        });
    }

    @Override
    public void takeBackReport(String id, ImageRepository.Callback<Void> callback) {
        ApiClient.service().takeBackReport(id).enqueue(new Done(callback));
    }

    @Override
    public void getActivity(@Nullable String cursor, ImageRepository.Callback<ActivityPage> callback) {
        ApiClient.service().getActivity(PAGE_SIZE, cursor)
                .enqueue(new Answer<ApiDtos.ActivityPage, ActivityPage>(callback) {
                    @Override
                    ActivityPage map(ApiDtos.ActivityPage body) {
                        return Mappers.toActivityPage(body);
                    }
                });
    }

    /** For requests that answer with nothing but whether they worked. */
    private static class Done implements Callback<Void> {

        private final ImageRepository.Callback<Void> callback;

        Done(ImageRepository.Callback<Void> callback) {
            this.callback = callback;
        }

        @Override
        public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
            if (response.isSuccessful()) {
                callback.onSuccess(null);
            } else {
                callback.onError(ApiErrors.describe(response));
            }
        }

        @Override
        public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
            callback.onError(ApiErrors.describe(t));
        }
    }

    /** Hands a successful answer, turned into the app's model, or what went wrong. */
    private abstract static class Answer<D, T> implements Callback<D> {

        private final ImageRepository.Callback<T> callback;

        Answer(ImageRepository.Callback<T> callback) {
            this.callback = callback;
        }

        abstract T map(D body);

        @Override
        public void onResponse(@NonNull Call<D> call, @NonNull Response<D> response) {
            D body = response.body();
            if (!response.isSuccessful() || body == null) {
                callback.onError(ApiErrors.describe(response));
                return;
            }
            callback.onSuccess(map(body));
        }

        @Override
        public void onFailure(@NonNull Call<D> call, @NonNull Throwable t) {
            callback.onError(ApiErrors.describe(t));
        }
    }
}
