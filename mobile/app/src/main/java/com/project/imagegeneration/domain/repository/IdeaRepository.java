package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.Idea;

import java.util.List;

public interface IdeaRepository {
    List<Idea> getIdeas();

    @Nullable
    Idea findById(String id);
}
