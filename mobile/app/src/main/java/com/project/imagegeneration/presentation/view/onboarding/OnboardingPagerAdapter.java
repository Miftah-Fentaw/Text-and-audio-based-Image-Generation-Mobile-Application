package com.project.imagegeneration.presentation.view.onboarding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.R;

public class OnboardingPagerAdapter extends RecyclerView.Adapter<OnboardingPagerAdapter.OnboardingViewHolder> {

    private final String[] titles = {
            "Welcome to AI Generator",
            "Text & Audio Prompts",
            "Secure Cloud Storage"
    };

    private final String[] descriptions = {
            "Create stunning images effortlessly using artificial intelligence.",
            "Type your creative ideas or speak directly into the app using voice recording.",
            "All your generated images and history are synced securely with Supabase & Cloudflare R2."
    };

    @NonNull
    @Override
    public OnboardingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding_page, parent, false);
        return new OnboardingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OnboardingViewHolder holder, int position) {
        holder.titleTextView.setText(titles[position]);
        holder.descTextView.setText(descriptions[position]);
    }

    @Override
    public int getItemCount() {
        return 3;
    }

    static class OnboardingViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView, descTextView;

        public OnboardingViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.tv_title);
            descTextView = itemView.findViewById(R.id.tv_description);
        }
    }
}
