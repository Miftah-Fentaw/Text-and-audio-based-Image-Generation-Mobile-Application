package media.mint.app.presentation.view.settings;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import media.mint.app.BuildConfig;
import media.mint.app.R;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.databinding.FragmentSettingsBinding;
import media.mint.app.domain.model.AspectRatio;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.AuthRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Notifications;
import media.mint.app.presentation.view.Rows;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.about.AboutFragment;
import media.mint.app.presentation.view.legal.LegalActivity;
import media.mint.app.util.ServiceLocator;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/** How the app looks and makes images, storage, and the server address in development builds. */
public class SettingsFragment extends Fragment {

    /** Languages offered for speech, besides the one of the phone. */
    private static final String[] LANGUAGES = {"en-US", "en-GB", "es-ES", "fr-FR", "de-DE", "it-IT",
            "pt-BR", "nl-NL", "ar-SA", "am-ET", "sw-KE", "hi-IN", "tr-TR", "ru-RU", "zh-CN", "ja-JP", "ko-KR"};

    private final AppPreferences preferences = ServiceLocator.preferences();
    private FragmentSettingsBinding binding;

    private final ActivityResultLauncher<String> storagePermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                preferences.setAutoSave(granted);
                if (binding != null) {
                    Rows.setChecked(binding.rowAutoSave, granted);
                    if (!granted) {
                        Ui.message(binding.getRoot(), R.string.storage_denied, Snackbar.LENGTH_LONG).show();
                    }
                }
            });
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                preferences.setNotifyEnabled(granted);
                if (binding != null) {
                    Rows.setChecked(binding.rowNotify, granted);
                    if (!granted) {
                        Ui.message(binding.getRoot(), R.string.notify_denied, Snackbar.LENGTH_LONG)
                                .setAction(R.string.open_settings, v -> openNotificationSettings())
                                .show();
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.settings);
        setUpTheme();
        setUpCreating();
        setUpStorage();
        setUpServer();

        Rows.link(binding.rowAbout, R.drawable.ic_help, R.string.about, null,
                () -> Navigator.from(this).open(new AboutFragment()));
        Rows.link(binding.rowPrivacy, R.drawable.ic_shield, R.string.privacy_policy, null,
                () -> LegalActivity.openPrivacy(requireContext()));
        Rows.link(binding.rowTerms, R.drawable.ic_document, R.string.terms_of_service, null,
                () -> LegalActivity.openTerms(requireContext()));
        binding.version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
    }

    @Override
    public void onResume() {
        super.onResume();
        // The user may have turned notifications off in the phone's settings
        Rows.setChecked(binding.rowNotify, preferences.isNotifyEnabled() && Notifications.areAllowed(requireContext()));
    }

    // Appearance

    private void setUpTheme() {
        MaterialButton[] buttons = {binding.themeDark, binding.themeLight, binding.themeSystem};
        String[] themes = {AppPreferences.THEME_DARK, AppPreferences.THEME_LIGHT, AppPreferences.THEME_SYSTEM};
        for (int i = 0; i < buttons.length; i++) {
            String theme = themes[i];
            buttons[i].setChecked(theme.equals(preferences.getTheme()));
            buttons[i].setOnClickListener(v -> {
                for (MaterialButton button : buttons) {
                    button.setChecked(button == v);
                }
                if (!theme.equals(preferences.getTheme())) {
                    // The screen is made again in the new colours
                    preferences.setTheme(theme);
                }
            });
        }
    }

    // Creating

    private void setUpCreating() {
        Rows.link(binding.rowStyle, R.drawable.ic_palette, R.string.default_style,
                preferences.getDefaultStyle().getName(), this::chooseStyle);
        Rows.link(binding.rowRatio, R.drawable.ic_aspect, R.string.default_ratio,
                ratioName(preferences.getDefaultRatio()), this::chooseRatio);
        Rows.link(binding.rowVoiceMode, R.drawable.ic_mic, R.string.voice_mode,
                getString(voiceModeName()), this::chooseVoiceMode);
        Rows.link(binding.rowLanguage, R.drawable.ic_language, R.string.voice_language,
                languageName(preferences.getVoiceLanguage()), this::chooseLanguage);
        User user = ServiceLocator.auth().getCurrentUser();
        Rows.toggle(binding.rowShare, R.drawable.ic_public, R.string.share_default,
                getString(R.string.share_default_summary), user != null && user.isDefaultPublic(), this::setShareDefault);
        Rows.toggle(binding.rowAutoSave, R.drawable.ic_photos, R.string.auto_save,
                getString(R.string.auto_save_summary), preferences.isAutoSave(), this::setAutoSave);
        Rows.toggle(binding.rowNotify, R.drawable.ic_bell, R.string.notify,
                getString(R.string.notify_summary), preferences.isNotifyEnabled(), this::setNotify);
    }

    private void chooseStyle() {
        List<ImageStyle> styles = ServiceLocator.content().getContent().getStyles();
        if (styles.isEmpty()) {
            // Not loaded from the server yet
            ServiceLocator.content().refresh();
            Ui.message(binding.getRoot(), R.string.content_not_loaded, Snackbar.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[styles.size()];
        for (int i = 0; i < styles.size(); i++) {
            names[i] = styles.get(i).getName();
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.default_style)
                .setSingleChoiceItems(names, styles.indexOf(preferences.getDefaultStyle()), (dialog, which) -> {
                    preferences.setDefaultStyle(styles.get(which));
                    Rows.setValue(binding.rowStyle, names[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseRatio() {
        AspectRatio[] ratios = AspectRatio.values();
        String[] names = new String[ratios.length];
        for (int i = 0; i < ratios.length; i++) {
            names[i] = ratioName(ratios[i]);
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.default_ratio)
                .setSingleChoiceItems(names, preferences.getDefaultRatio().ordinal(), (dialog, which) -> {
                    preferences.setDefaultRatio(ratios[which]);
                    Rows.setValue(binding.rowRatio, names[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String ratioName(AspectRatio ratio) {
        return getString(R.string.ratio_chip, getString(ratio.label), ratio.value);
    }

    private int voiceModeName() {
        return AppPreferences.VOICE_ON_SERVER.equals(preferences.getVoiceMode())
                ? R.string.voice_mode_server : R.string.voice_mode_phone;
    }

    private void chooseVoiceMode() {
        String[] modes = {AppPreferences.VOICE_ON_PHONE, AppPreferences.VOICE_ON_SERVER};
        String[] names = {getString(R.string.voice_mode_phone), getString(R.string.voice_mode_server)};
        int checked = AppPreferences.VOICE_ON_SERVER.equals(preferences.getVoiceMode()) ? 1 : 0;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.voice_mode)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    preferences.setVoiceMode(modes[which]);
                    Rows.setValue(binding.rowVoiceMode, names[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String languageName(String tag) {
        if (tag.isEmpty()) {
            return getString(R.string.voice_language_phone);
        }
        Locale locale = Locale.forLanguageTag(tag);
        String name = locale.getDisplayName(locale);
        return name.isEmpty() ? tag : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    private void chooseLanguage() {
        String[] tags = new String[LANGUAGES.length + 1];
        String[] names = new String[tags.length];
        tags[0] = "";
        System.arraycopy(LANGUAGES, 0, tags, 1, LANGUAGES.length);
        int checked = 0;
        for (int i = 0; i < tags.length; i++) {
            names[i] = languageName(tags[i]);
            if (tags[i].equals(preferences.getVoiceLanguage())) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.voice_language)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    preferences.setVoiceLanguage(tags[which]);
                    Rows.setValue(binding.rowLanguage, names[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Android 9 and older need a permission to add to the photos. */
    private void setAutoSave(boolean enabled) {
        if (enabled && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        preferences.setAutoSave(enabled);
    }

    private void setNotify(boolean enabled) {
        if (enabled && !Notifications.areAllowed(requireContext())) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                    && !preferences.hasAskedForNotifications()) {
                preferences.setAskedForNotifications();
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                // Asked before, or turned off for the app: only the phone's settings can turn them on
                Rows.setChecked(binding.rowNotify, false);
                openNotificationSettings();
            }
            return;
        }
        preferences.setNotifyEnabled(enabled);
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null));
        }
        startActivity(intent);
    }

    // Storage

    private void setUpStorage() {
        Rows.link(binding.rowClear, R.drawable.ic_delete, R.string.clear_creations, null, () ->
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.clear_creations_question)
                        .setMessage(R.string.clear_creations_message)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.clear, (dialog, which) -> clearCreations())
                        .show());
        binding.rowClear.rowIcon.setImageTintList(ContextCompat.getColorStateList(requireContext(), R.color.error));
        binding.rowClear.rowIcon.setBackgroundResource(R.drawable.bg_circle_error);

        Rows.link(binding.rowCache, R.drawable.ic_sweep, R.string.clear_cache,
                getString(R.string.clear_cache_summary), this::clearCache);
    }

    private void clearCreations() {
        ServiceLocator.library().clearCreations(new LibraryRepository.Result() {
            @Override
            public void onSuccess() {
                if (binding != null) {
                    Ui.message(binding.getRoot(), R.string.creations_cleared, Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null) {
                    Ui.message(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Kept with the account on the server, so it follows the user to other phones. */
    private void setShareDefault(boolean shared) {
        ServiceLocator.auth().setDefaultPublic(shared, new AuthRepository.Callback() {
            @Override
            public void onSuccess(@Nullable User user) {
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null) {
                    Rows.setChecked(binding.rowShare, !shared);
                    Ui.message(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void clearCache() {
        Glide.get(requireContext()).clearMemory();
        android.content.Context app = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            Glide.get(app).clearDiskCache();
            if (binding != null) {
                binding.getRoot().post(() -> {
                    if (binding != null) {
                        Ui.message(binding.getRoot(), R.string.cache_cleared, Snackbar.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // Server

    /** Development builds can point at another computer, since its address changes from network to network. */
    private void setUpServer() {
        Ui.show(binding.serverSection, BuildConfig.DEBUG);
        if (!BuildConfig.DEBUG) {
            return;
        }
        binding.etServer.setText(preferences.getServerUrl());
        String supabase = Uri.parse(BuildConfig.SUPABASE_URL).getHost();
        binding.accounts.setText(supabase != null && ServiceLocator.auth().isSetUp()
                ? getString(R.string.supabase_where, supabase) : getString(R.string.supabase_not_set_up));
        Ui.onDone(binding.etServer, this::testServer);
        binding.btnServerTest.setOnClickListener(v -> testServer());
        binding.btnServerDefault.setOnClickListener(v -> {
            preferences.setServerUrl(null);
            binding.etServer.setText(preferences.getServerUrl());
            binding.tilServer.setError(null);
            Ui.showMessage(binding.serverStatus, getString(R.string.server_saved), false);
        });
    }

    private void testServer() {
        String url = String.valueOf(binding.etServer.getText()).trim();
        boolean valid = url.startsWith("http://") || url.startsWith("https://");
        if (!Ui.check(binding.tilServer, valid && Uri.parse(url).getHost() != null, R.string.server_invalid)) {
            return;
        }
        if (!url.endsWith("/")) {
            url += "/";
            binding.etServer.setText(url);
        }
        Ui.hideKeyboard(requireActivity(), binding.etServer);
        preferences.setServerUrl(url);
        binding.btnServerTest.setEnabled(false);
        binding.btnServerTest.setText(R.string.server_testing);
        ServiceLocator.images().checkServer(new ImageRepository.Callback<String>() {
            @Override
            public void onSuccess(String result) {
                showServerResult(getString(R.string.server_ok, result), false);
            }

            @Override
            public void onError(String errorMessage) {
                showServerResult(getString(R.string.server_failed, errorMessage), true);
            }
        });
    }

    private void showServerResult(String text, boolean problem) {
        if (binding == null) {
            return;
        }
        binding.btnServerTest.setEnabled(true);
        binding.btnServerTest.setText(R.string.server_test);
        Ui.showMessage(binding.serverStatus, text, problem);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
