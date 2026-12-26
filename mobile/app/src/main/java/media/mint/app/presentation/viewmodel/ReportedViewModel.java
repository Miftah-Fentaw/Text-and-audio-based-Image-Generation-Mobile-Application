package media.mint.app.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import media.mint.app.domain.model.ReportedImage;
import media.mint.app.domain.repository.FeedRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.presentation.state.UiState;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.List;

/** The shared images the user reported, and taking reports back. */
public class ReportedViewModel extends ViewModel {

    /** Says how taking a report back went. */
    public interface Result {
        void onDone(boolean shownAgain, String message);
    }

    private final FeedRepository feed = ServiceLocator.feed();
    private final MutableLiveData<List<ReportedImage>> items = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<UiState<Void>> state = new MutableLiveData<>(UiState.idle());
    private boolean loaded;
    private int round;

    public LiveData<List<ReportedImage>> getItems() {
        return items;
    }

    public LiveData<UiState<Void>> getState() {
        return state;
    }

    public void loadIfNeeded() {
        UiState<Void> current = state.getValue();
        if (!loaded && (current == null || current.getStatus() != UiState.Status.LOADING)) {
            refresh();
        }
    }

    /** The connection is back: loads what couldn't be loaded without it. */
    public void reloadIfFailed() {
        UiState<Void> current = state.getValue();
        if (current != null && current.getStatus() == UiState.Status.ERROR) {
            refresh();
        }
    }

    public void refresh() {
        int current = ++round;
        state.setValue(UiState.loading());
        feed.getReported(new ImageRepository.Callback<List<ReportedImage>>() {
            @Override
            public void onSuccess(List<ReportedImage> result) {
                if (current != round) {
                    return;
                }
                loaded = true;
                items.setValue(result);
                state.setValue(UiState.success(null));
            }

            @Override
            public void onError(String errorMessage) {
                if (current == round) {
                    state.setValue(UiState.error(errorMessage));
                }
            }
        });
    }

    /** After a failed refresh was reported, the list that was shown stays as it is. */
    public void errorShown() {
        state.setValue(UiState.success(null));
    }

    /** Shows the image in Explore again, and takes it off the list. */
    public void showAgain(ReportedImage reported, Result result) {
        String id = reported.getImage().getId();
        feed.takeBackReport(id, new ImageRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                remove(id);
                result.onDone(true, "");
            }

            @Override
            public void onError(String errorMessage) {
                result.onDone(false, errorMessage);
            }
        });
    }

    private void remove(String id) {
        List<ReportedImage> list = new ArrayList<>();
        List<ReportedImage> shown = items.getValue();
        if (shown != null) {
            list.addAll(shown);
        }
        if (list.removeIf(item -> item.getImage().getId().equals(id))) {
            items.setValue(list);
        }
    }
}
