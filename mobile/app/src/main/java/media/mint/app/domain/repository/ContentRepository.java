package media.mint.app.domain.repository;

import androidx.lifecycle.LiveData;

import media.mint.app.domain.model.AppContent;

/**
 * Ideas, styles, themes, prompt tips and prompt words, from the server's database. The last content
 * loaded is kept on the phone, so it shows at once and without a connection.
 */
public interface ContentRepository {

    enum Status { LOADING, READY, FAILED }

    /** The content now: the last loaded, or empty before the first load. */
    AppContent getContent();

    /** The content, again each time a newer one arrives. */
    LiveData<AppContent> observe();

    LiveData<Status> getStatus();

    /** Asks the server for newer content. Cheap when nothing changed. */
    void refresh();
}
