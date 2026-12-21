package media.mint.app.data.api;

import androidx.annotation.Nullable;

import media.mint.app.data.model.ApiDtos;
import media.mint.app.domain.model.Activity;
import media.mint.app.domain.model.ActivityPage;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.AppContent;
import media.mint.app.domain.model.Creator;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.domain.model.PromptTip;
import media.mint.app.domain.model.PromptWordGroup;
import media.mint.app.domain.model.PublicImage;
import media.mint.app.domain.model.ReportedImage;
import media.mint.app.domain.model.Theme;
import media.mint.app.domain.model.User;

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
                            model.provider, model.speed, model.aspectRatios, model.supportsNegativePrompt,
                            model.available == null || model.available, model.needs));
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
                dto.avatarUrl, "public".equals(dto.defaultVisibility));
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

    // Content

    public static AppContent toContent(@Nullable ApiDtos.Content dto) {
        if (dto == null) {
            return AppContent.empty();
        }
        List<Theme> themes = new ArrayList<>();
        if (dto.themes != null) {
            for (ApiDtos.Theme theme : dto.themes) {
                if (theme != null && theme.id != null) {
                    themes.add(new Theme(theme.id, theme.name != null ? theme.name : theme.id, theme.description));
                }
            }
        }
        List<ImageStyle> styles = new ArrayList<>();
        if (dto.styles != null) {
            for (ApiDtos.Style style : dto.styles) {
                if (style != null && style.id != null) {
                    styles.add(new ImageStyle(style.id, style.name != null ? style.name : style.id, style.description,
                            style.promptWords, style.monochrome, style.pictureUrl));
                }
            }
        }
        List<Idea> ideas = new ArrayList<>();
        if (dto.ideas != null) {
            for (ApiDtos.Idea idea : dto.ideas) {
                if (idea != null && idea.id != null && idea.prompt != null) {
                    ideas.add(new Idea(idea.id, idea.title != null ? idea.title : idea.prompt, idea.prompt,
                            idea.theme, idea.style, idea.aspectRatio, idea.tags, idea.pictureUrl));
                }
            }
        }
        List<PromptTip> tips = new ArrayList<>();
        if (dto.tips != null) {
            for (ApiDtos.Tip tip : dto.tips) {
                if (tip != null && tip.id != null && tip.title != null) {
                    tips.add(new PromptTip(tip.id, tip.title, tip.body, tip.before, tip.after));
                }
            }
        }
        List<PromptWordGroup> groups = new ArrayList<>();
        if (dto.promptWords != null) {
            for (ApiDtos.PromptWordGroup group : dto.promptWords) {
                if (group != null && group.id != null && group.words != null && !group.words.isEmpty()) {
                    groups.add(new PromptWordGroup(group.id, group.name != null ? group.name : group.id, group.kind,
                            group.words));
                }
            }
        }
        return new AppContent(themes, styles, ideas, tips, groups);
    }
}
