package com.project.imagegeneration.data.local;

import android.content.Context;

import androidx.annotation.Nullable;

import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.domain.model.Theme;
import com.project.imagegeneration.domain.repository.IdeaRepository;

import java.util.Arrays;
import java.util.List;

/** The prompt ideas that come with the app. */
public class LocalIdeaRepository implements IdeaRepository {
    private final Context context;

    public LocalIdeaRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public List<Idea> getIdeas() {
        return Arrays.asList(
                idea("garden", R.string.idea_garden, R.string.idea_garden_prompt,
                        Theme.NATURE, ImageStyle.THREE_D, R.drawable.idea_garden),
                idea("moon", R.string.idea_moon, R.string.idea_moon_prompt,
                        Theme.SPACE, ImageStyle.ILLUSTRATION, R.drawable.idea_moon),
                idea("coffee", R.string.idea_coffee, R.string.idea_coffee_prompt,
                        Theme.FOOD, ImageStyle.PHOTO, R.drawable.idea_coffee),
                idea("fox", R.string.idea_fox, R.string.idea_fox_prompt,
                        Theme.ANIMALS, ImageStyle.ILLUSTRATION, R.drawable.idea_fox),
                idea("skycity", R.string.idea_skycity, R.string.idea_skycity_prompt,
                        Theme.FANTASY, ImageStyle.WATERCOLOR, R.drawable.idea_skycity),
                idea("neon", R.string.idea_neon, R.string.idea_neon_prompt,
                        Theme.PLACES, ImageStyle.COMIC, R.drawable.idea_neon),
                idea("whale", R.string.idea_whale, R.string.idea_whale_prompt,
                        Theme.ANIMALS, ImageStyle.WATERCOLOR, R.drawable.idea_whale),
                idea("lighthouse", R.string.idea_lighthouse, R.string.idea_lighthouse_prompt,
                        Theme.PLACES, ImageStyle.PHOTO, R.drawable.idea_lighthouse),
                idea("treehouse", R.string.idea_treehouse, R.string.idea_treehouse_prompt,
                        Theme.FANTASY, ImageStyle.THREE_D, R.drawable.idea_treehouse),
                idea("balloons", R.string.idea_balloons, R.string.idea_balloons_prompt,
                        Theme.NATURE, ImageStyle.PHOTO, R.drawable.idea_balloons),
                idea("planet", R.string.idea_planet, R.string.idea_planet_prompt,
                        Theme.SPACE, ImageStyle.PIXEL, R.drawable.idea_planet),
                idea("ramen", R.string.idea_ramen, R.string.idea_ramen_prompt,
                        Theme.FOOD, ImageStyle.COMIC, R.drawable.idea_ramen));
    }

    @Nullable
    @Override
    public Idea findById(String id) {
        for (Idea idea : getIdeas()) {
            if (idea.getId().equals(id)) {
                return idea;
            }
        }
        return null;
    }

    private Idea idea(String id, int title, int prompt, Theme theme, ImageStyle style, int picture) {
        return new Idea(id, context.getString(title), context.getString(prompt), theme, style, picture);
    }
}
