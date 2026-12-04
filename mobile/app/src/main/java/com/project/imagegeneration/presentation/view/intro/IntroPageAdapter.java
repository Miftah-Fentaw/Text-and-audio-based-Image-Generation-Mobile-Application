package com.project.imagegeneration.presentation.view.intro;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemIntroBinding;

class IntroPageAdapter extends RecyclerView.Adapter<IntroPageAdapter.Holder> {

    private final IntroActivity.Page[] pages;

    IntroPageAdapter(IntroActivity.Page[] pages) {
        this.pages = pages;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemIntroBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        IntroActivity.Page page = pages[position];
        holder.binding.picture.setImageResource(page.picture);
        holder.binding.title.setText(page.title);
        holder.binding.message.setText(page.message);
    }

    @Override
    public int getItemCount() {
        return pages.length;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemIntroBinding binding;

        Holder(ItemIntroBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
