package media.mint.app.domain.repository;

import androidx.annotation.Nullable;

import media.mint.app.domain.model.Idea;

import java.util.List;

public interface IdeaRepository {
    List<Idea> getIdeas();

    @Nullable
    Idea findById(String id);
}
