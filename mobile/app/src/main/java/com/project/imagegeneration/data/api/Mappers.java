package com.project.imagegeneration.data.api;

import androidx.annotation.Nullable;

import com.project.imagegeneration.data.model.ApiDtos;
import com.project.imagegeneration.domain.model.Activity;
import com.project.imagegeneration.domain.model.ActivityPage;
import com.project.imagegeneration.domain.model.AiModel;
import com.project.imagegeneration.domain.model.Creator;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ModelCatalog;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.domain.model.ReportedImage;
import com.project.imagegeneration.domain.model.User;

import java.util.ArrayList;
import java.util.List;

/** Turns the server's answers into the app's own models. */
public final class Mappers {

    private Mappers() {
    }

    public static HistoryItem toItem(ApiDtos.Generation dto) {
        return new HistoryItem(
                dto.id,
                dto.prompt != null ? dto.prompt : "",
                dto.imageUrl,
                dto.createdAt,
                "audio".equals(dto.inputType),
                dto.style,
                dto.aspectRatio,
                dto.negativePrompt,
                dto.thumbnailUrl,
                dto.model != null ? dto.model.id : null,
                dto.model != null ? dto.model.name : null,
                "public".equals(dto.visibility),
                dto.favoriteCount);
    }

    /** Finished images only: the others have nothing to show. */
    public static List<HistoryItem> toItems(@Nullable List<ApiDtos.Generation> dtos) {
        List<HistoryItem> items = new ArrayList<>();
        if (dtos != null) {
            for (ApiDtos.Generation dto : dtos) {
                if (dto != null && dto.id != null && dto.imageUrl != null && "completed".equals(dto.status)) {
                    items.add(toItem(dto));
                }
            }
        }
        return items;
    }

    public static PublicImage toPublicImage(ApiDtos.PublicImage dto) {
        ApiDtos.Author author = dto.author != null ? dto.author : new ApiDtos.Author();
        return new PublicImage(
                dto.id,
                dto.prompt != null ? dto.prompt : "",
                dto.negativePrompt,
                dto.style,
                dto.aspectRatio,
                "audio".equals(dto.inputType),
                dto.model != null ? dto.model.id : null,
                dto.model != null ? dto.model.name : null,
                dto.imageUrl,
                dto.thumbnailUrl,
                dto.favoriteCount,
                dto.isFavorite,
                dto.isMine,
                author.id != null ? author.id : "",
                author.name != null ? author.name : "",
                author.avatarUrl,
                dto.publishedAt);
    }

    public static List<PublicImage> toPublicImages(@Nullable List<ApiDtos.PublicImage> dtos) {
        List<PublicImage> images = new ArrayList<>();
        if (dtos != null) {
            for (ApiDtos.PublicImage dto : dtos) {
                if (dto != null && dto.id != null && dto.imageUrl != null && !dto.imageUrl.isEmpty()) {
                    images.add(toPublicImage(dto));
                }
            }
        }
        return images;
    }

    public static ModelCatalog toCatalog(@Nullable ApiDtos.Models dto) {
        List<AiModel> models = new ArrayList<>();
        if (dto == null) {
            return new ModelCatalog(models, null, false);
        }
        if (dto.items != null) {
            for (ApiDtos.Model model : dto.items) {
                if (model != null && model.id != null) {
                    models.add(new AiModel(model.id, model.name != null ? model.name : model.id, model.description,
                            model.provider, model.speed, model.aspectRatios, model.supportsNegativePrompt));
                }
            }
        }
        return new ModelCatalog(models, dto.defaultId, dto.voice);
    }

    public static User toUser(ApiDtos.Me dto) {
        if (dto == null || dto.id == null) {
            throw new IllegalStateException("The answer has no user");
        }
        return new User(dto.id, dto.name != null ? dto.name : "", dto.email != null ? dto.email : "",
                dto.avatarUrl, "public".equals(dto.defaultVisibility), dto.isAnonymous);
    }

    /** Hearts without an image or a person are left out. */
    public static ActivityPage toActivityPage(ApiDtos.ActivityPage dto) {
        List<Activity> items = new ArrayList<>();
        if (dto.items != null) {
            for (ApiDtos.Activity item : dto.items) {
                if (item == null || item.imageId == null || item.by == null || item.by.id == null) {
                    continue;
                }
                items.add(new Activity(item.imageId, item.prompt != null ? item.prompt : "",
                        item.thumbnailUrl != null ? item.thumbnailUrl : "", item.isPublic, item.by.id,
                        item.by.name != null ? item.by.name : "", item.by.avatarUrl, item.at != null ? item.at : ""));
            }
        }
        return new ActivityPage(items, dto.nextCursor);
    }

    public static List<ReportedImage> toReported(@Nullable ApiDtos.ReportedList dto) {
        List<ReportedImage> items = new ArrayList<>();
        if (dto == null || dto.items == null) {
            return items;
        }
        for (ApiDtos.Reported item : dto.items) {
            if (item == null || item.image == null || item.image.id == null) {
                continue;
            }
            items.add(new ReportedImage(toPublicImage(item.image), item.reason != null ? item.reason : "other",
                    item.reportedAt != null ? item.reportedAt : ""));
        }
        return items;
    }

    public static Creator toCreator(ApiDtos.Profile dto) {
        return new Creator(dto.id, dto.name != null ? dto.name : "", dto.avatarUrl, dto.publicImages,
                dto.favoritesReceived, dto.joinedAt);
    }
}
