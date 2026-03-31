package com.tunawicara.app;

import android.app.Activity;
import android.app.Service;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.tunawicara.app.data.audio.AudioPlayerManager;
import com.tunawicara.app.data.audio.AudioRecorderManager;
import com.tunawicara.app.data.audio.SpeechAnalyzer;
import com.tunawicara.app.data.audio.SpeechClassifier;
import com.tunawicara.app.data.audio.TextToSpeechManager;
import com.tunawicara.app.data.local.PuzzleRewardDataStore;
import com.tunawicara.app.data.local.room.AppDatabase;
import com.tunawicara.app.data.local.room.dao.PendingSessionDao;
import com.tunawicara.app.data.local.room.dao.TestingResultDao;
import com.tunawicara.app.data.repository.DailySessionRepositoryImpl;
import com.tunawicara.app.data.repository.ExerciseRepositoryImpl;
import com.tunawicara.app.data.repository.FirebaseAuthRepository;
import com.tunawicara.app.data.repository.MateriWicaraRepositoryImpl;
import com.tunawicara.app.data.repository.SpeechRepositoryImpl;
import com.tunawicara.app.data.repository.TestingResultRepositoryImpl;
import com.tunawicara.app.di.DatabaseModule;
import com.tunawicara.app.di.DatabaseModule_ProvideAppDatabaseFactory;
import com.tunawicara.app.di.DatabaseModule_ProvidePendingSessionDaoFactory;
import com.tunawicara.app.di.DatabaseModule_ProvideTestingResultDaoFactory;
import com.tunawicara.app.di.FirebaseModule;
import com.tunawicara.app.di.FirebaseModule_ProvideFirebaseAuthFactory;
import com.tunawicara.app.di.FirebaseModule_ProvideFirebaseFirestoreFactory;
import com.tunawicara.app.di.FirebaseModule_ProvideFirebaseStorageFactory;
import com.tunawicara.app.di.PuzzleRewardModule;
import com.tunawicara.app.di.PuzzleRewardModule_ProvidePuzzleRewardDataStoreFactory;
import com.tunawicara.app.di.PuzzleRewardModule_ProvidePuzzleRewardRepositoryFactory;
import com.tunawicara.app.domain.repository.DailySessionRepository;
import com.tunawicara.app.domain.repository.PuzzleRewardRepository;
import com.tunawicara.app.domain.repository.SpeechRepository;
import com.tunawicara.app.domain.repository.TestingResultRepository;
import com.tunawicara.app.domain.usecase.AnalyzeSpeechUseCase;
import com.tunawicara.app.domain.usecase.ClassifyAudioUseCase;
import com.tunawicara.app.domain.usecase.GetExercisesUseCase;
import com.tunawicara.app.domain.usecase.GetMasteredWordsUseCase;
import com.tunawicara.app.domain.usecase.GetMateriWithProgressUseCase;
import com.tunawicara.app.domain.usecase.GetWordStatisticsUseCase;
import com.tunawicara.app.domain.usecase.RecognizeSpeechFromFileUseCase;
import com.tunawicara.app.domain.usecase.RecordSpeechUseCase;
import com.tunawicara.app.domain.usecase.SaveDailySessionUseCase;
import com.tunawicara.app.domain.usecase.SaveTestingResultUseCase;
import com.tunawicara.app.domain.usecase.UnlockPuzzlePieceUseCase;
import com.tunawicara.app.presentation.auth.AuthViewModel;
import com.tunawicara.app.presentation.auth.AuthViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.exercise.SpeechPracticeViewModel;
import com.tunawicara.app.presentation.exercise.SpeechPracticeViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.home.HomeViewModel;
import com.tunawicara.app.presentation.home.HomeViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.laporan.LaporanViewModel;
import com.tunawicara.app.presentation.laporan.LaporanViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.latihan.LatihanViewModel;
import com.tunawicara.app.presentation.latihan.LatihanViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.profil.ProfilViewModel;
import com.tunawicara.app.presentation.profil.ProfilViewModel_HiltModules_KeyModule_ProvideFactory;
import com.tunawicara.app.presentation.trofi.PuzzleRewardViewModelWrapper;
import com.tunawicara.app.presentation.trofi.PuzzleRewardViewModelWrapper_HiltModules_KeyModule_ProvideFactory;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.flags.HiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.Preconditions;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava"
})
public final class DaggerSpeechTherapyApplication_HiltComponents_SingletonC {
  private DaggerSpeechTherapyApplication_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    /**
     * @deprecated This module is declared, but an instance is not used in the component. This method is a no-op. For more, see https://dagger.dev/unused-modules.
     */
    @Deprecated
    public Builder databaseModule(DatabaseModule databaseModule) {
      Preconditions.checkNotNull(databaseModule);
      return this;
    }

    /**
     * @deprecated This module is declared, but an instance is not used in the component. This method is a no-op. For more, see https://dagger.dev/unused-modules.
     */
    @Deprecated
    public Builder firebaseModule(FirebaseModule firebaseModule) {
      Preconditions.checkNotNull(firebaseModule);
      return this;
    }

    /**
     * @deprecated This module is declared, but an instance is not used in the component. This method is a no-op. For more, see https://dagger.dev/unused-modules.
     */
    @Deprecated
    public Builder hiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule(
        HiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule hiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule) {
      Preconditions.checkNotNull(hiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule);
      return this;
    }

    /**
     * @deprecated This module is declared, but an instance is not used in the component. This method is a no-op. For more, see https://dagger.dev/unused-modules.
     */
    @Deprecated
    public Builder puzzleRewardModule(PuzzleRewardModule puzzleRewardModule) {
      Preconditions.checkNotNull(puzzleRewardModule);
      return this;
    }

    public SpeechTherapyApplication_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new SingletonCImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements SpeechTherapyApplication_HiltComponents.ActivityRetainedC.Builder {
    private final SingletonCImpl singletonCImpl;

    private ActivityRetainedCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ActivityRetainedC build() {
      return new ActivityRetainedCImpl(singletonCImpl);
    }
  }

  private static final class ActivityCBuilder implements SpeechTherapyApplication_HiltComponents.ActivityC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(singletonCImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements SpeechTherapyApplication_HiltComponents.FragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements SpeechTherapyApplication_HiltComponents.ViewWithFragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements SpeechTherapyApplication_HiltComponents.ViewC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements SpeechTherapyApplication_HiltComponents.ViewModelC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(singletonCImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements SpeechTherapyApplication_HiltComponents.ServiceC.Builder {
    private final SingletonCImpl singletonCImpl;

    private Service service;

    private ServiceCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public SpeechTherapyApplication_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(singletonCImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends SpeechTherapyApplication_HiltComponents.ViewWithFragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    private ViewWithFragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends SpeechTherapyApplication_HiltComponents.FragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    private FragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        Fragment fragmentParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends SpeechTherapyApplication_HiltComponents.ViewC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    private ViewCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends SpeechTherapyApplication_HiltComponents.ActivityC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    private ActivityCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, Activity activityParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    @Override
    public void injectMainActivity(MainActivity mainActivity) {
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl));
    }

    @Override
    public Set<String> getViewModelKeys() {
      return ImmutableSet.<String>of(AuthViewModel_HiltModules_KeyModule_ProvideFactory.provide(), HomeViewModel_HiltModules_KeyModule_ProvideFactory.provide(), LaporanViewModel_HiltModules_KeyModule_ProvideFactory.provide(), LatihanViewModel_HiltModules_KeyModule_ProvideFactory.provide(), ProfilViewModel_HiltModules_KeyModule_ProvideFactory.provide(), PuzzleRewardViewModelWrapper_HiltModules_KeyModule_ProvideFactory.provide(), SpeechPracticeViewModel_HiltModules_KeyModule_ProvideFactory.provide());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }
  }

  private static final class ViewModelCImpl extends SpeechTherapyApplication_HiltComponents.ViewModelC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    private Provider<AuthViewModel> authViewModelProvider;

    private Provider<HomeViewModel> homeViewModelProvider;

    private Provider<LaporanViewModel> laporanViewModelProvider;

    private Provider<LatihanViewModel> latihanViewModelProvider;

    private Provider<ProfilViewModel> profilViewModelProvider;

    private Provider<PuzzleRewardViewModelWrapper> puzzleRewardViewModelWrapperProvider;

    private Provider<SpeechPracticeViewModel> speechPracticeViewModelProvider;

    private ViewModelCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, SavedStateHandle savedStateHandleParam,
        ViewModelLifecycle viewModelLifecycleParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;

      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    private GetExercisesUseCase getExercisesUseCase() {
      return new GetExercisesUseCase(singletonCImpl.exerciseRepositoryImplProvider.get());
    }

    private GetMateriWithProgressUseCase getMateriWithProgressUseCase() {
      return new GetMateriWithProgressUseCase(singletonCImpl.materiWicaraRepositoryImplProvider.get());
    }

    private GetWordStatisticsUseCase getWordStatisticsUseCase() {
      return new GetWordStatisticsUseCase(singletonCImpl.bindDailySessionRepositoryProvider.get(), singletonCImpl.materiWicaraRepositoryImplProvider.get());
    }

    private AnalyzeSpeechUseCase analyzeSpeechUseCase() {
      return new AnalyzeSpeechUseCase(singletonCImpl.bindSpeechRepositoryProvider.get());
    }

    private ClassifyAudioUseCase classifyAudioUseCase() {
      return new ClassifyAudioUseCase(singletonCImpl.bindSpeechRepositoryProvider.get());
    }

    private RecognizeSpeechFromFileUseCase recognizeSpeechFromFileUseCase() {
      return new RecognizeSpeechFromFileUseCase(singletonCImpl.speechAnalyzerProvider.get());
    }

    private RecordSpeechUseCase recordSpeechUseCase() {
      return new RecordSpeechUseCase(singletonCImpl.bindSpeechRepositoryProvider.get());
    }

    private SaveTestingResultUseCase saveTestingResultUseCase() {
      return new SaveTestingResultUseCase(singletonCImpl.bindTestingResultRepositoryProvider.get());
    }

    private SaveDailySessionUseCase saveDailySessionUseCase() {
      return new SaveDailySessionUseCase(singletonCImpl.bindDailySessionRepositoryProvider.get());
    }

    private GetMasteredWordsUseCase getMasteredWordsUseCase() {
      return new GetMasteredWordsUseCase(singletonCImpl.bindDailySessionRepositoryProvider.get());
    }

    private UnlockPuzzlePieceUseCase unlockPuzzlePieceUseCase() {
      return new UnlockPuzzlePieceUseCase(singletonCImpl.providePuzzleRewardRepositoryProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.authViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.homeViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.laporanViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.latihanViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.profilViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.puzzleRewardViewModelWrapperProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.speechPracticeViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 6);
    }

    @Override
    public Map<String, Provider<ViewModel>> getHiltViewModelMap() {
      return ImmutableMap.<String, Provider<ViewModel>>builderWithExpectedSize(7).put("com.tunawicara.app.presentation.auth.AuthViewModel", ((Provider) authViewModelProvider)).put("com.tunawicara.app.presentation.home.HomeViewModel", ((Provider) homeViewModelProvider)).put("com.tunawicara.app.presentation.laporan.LaporanViewModel", ((Provider) laporanViewModelProvider)).put("com.tunawicara.app.presentation.latihan.LatihanViewModel", ((Provider) latihanViewModelProvider)).put("com.tunawicara.app.presentation.profil.ProfilViewModel", ((Provider) profilViewModelProvider)).put("com.tunawicara.app.presentation.trofi.PuzzleRewardViewModelWrapper", ((Provider) puzzleRewardViewModelWrapperProvider)).put("com.tunawicara.app.presentation.exercise.SpeechPracticeViewModel", ((Provider) speechPracticeViewModelProvider)).build();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.tunawicara.app.presentation.auth.AuthViewModel 
          return (T) new AuthViewModel(singletonCImpl.firebaseAuthRepositoryProvider.get());

          case 1: // com.tunawicara.app.presentation.home.HomeViewModel 
          return (T) new HomeViewModel(viewModelCImpl.getExercisesUseCase(), viewModelCImpl.getMateriWithProgressUseCase(), singletonCImpl.materiWicaraRepositoryImplProvider.get(), singletonCImpl.audioRecorderManagerProvider.get(), singletonCImpl.audioPlayerManagerProvider.get(), singletonCImpl.provideFirebaseAuthProvider.get(), viewModelCImpl.getWordStatisticsUseCase());

          case 2: // com.tunawicara.app.presentation.laporan.LaporanViewModel 
          return (T) new LaporanViewModel(singletonCImpl.bindDailySessionRepositoryProvider.get(), singletonCImpl.provideFirebaseAuthProvider.get());

          case 3: // com.tunawicara.app.presentation.latihan.LatihanViewModel 
          return (T) new LatihanViewModel(viewModelCImpl.getMateriWithProgressUseCase(), singletonCImpl.materiWicaraRepositoryImplProvider.get(), singletonCImpl.audioRecorderManagerProvider.get(), singletonCImpl.audioPlayerManagerProvider.get(), singletonCImpl.provideFirebaseAuthProvider.get(), singletonCImpl.providePuzzleRewardRepositoryProvider.get(), viewModelCImpl.analyzeSpeechUseCase(), viewModelCImpl.classifyAudioUseCase(), viewModelCImpl.recognizeSpeechFromFileUseCase(), viewModelCImpl.recordSpeechUseCase(), viewModelCImpl.saveTestingResultUseCase(), viewModelCImpl.saveDailySessionUseCase(), viewModelCImpl.getMasteredWordsUseCase(), singletonCImpl.textToSpeechManagerProvider.get());

          case 4: // com.tunawicara.app.presentation.profil.ProfilViewModel 
          return (T) new ProfilViewModel(singletonCImpl.firebaseAuthRepositoryProvider.get());

          case 5: // com.tunawicara.app.presentation.trofi.PuzzleRewardViewModelWrapper 
          return (T) new PuzzleRewardViewModelWrapper(singletonCImpl.providePuzzleRewardRepositoryProvider.get(), viewModelCImpl.unlockPuzzlePieceUseCase());

          case 6: // com.tunawicara.app.presentation.exercise.SpeechPracticeViewModel 
          return (T) new SpeechPracticeViewModel(viewModelCImpl.recordSpeechUseCase(), viewModelCImpl.analyzeSpeechUseCase(), viewModelCImpl.classifyAudioUseCase());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends SpeechTherapyApplication_HiltComponents.ActivityRetainedC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    private Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    private ActivityRetainedCImpl(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;

      initialize();

    }

    @SuppressWarnings("unchecked")
    private void initialize() {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(singletonCImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle 
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends SpeechTherapyApplication_HiltComponents.ServiceC {
    private final SingletonCImpl singletonCImpl;

    private final ServiceCImpl serviceCImpl = this;

    private ServiceCImpl(SingletonCImpl singletonCImpl, Service serviceParam) {
      this.singletonCImpl = singletonCImpl;


    }
  }

  private static final class SingletonCImpl extends SpeechTherapyApplication_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final SingletonCImpl singletonCImpl = this;

    private Provider<AppDatabase> provideAppDatabaseProvider;

    private Provider<PendingSessionDao> providePendingSessionDaoProvider;

    private Provider<FirebaseFirestore> provideFirebaseFirestoreProvider;

    private Provider<FirebaseAuth> provideFirebaseAuthProvider;

    private Provider<FirebaseStorage> provideFirebaseStorageProvider;

    private Provider<FirebaseAuthRepository> firebaseAuthRepositoryProvider;

    private Provider<ExerciseRepositoryImpl> exerciseRepositoryImplProvider;

    private Provider<MateriWicaraRepositoryImpl> materiWicaraRepositoryImplProvider;

    private Provider<AudioRecorderManager> audioRecorderManagerProvider;

    private Provider<AudioPlayerManager> audioPlayerManagerProvider;

    private Provider<DailySessionRepositoryImpl> dailySessionRepositoryImplProvider;

    private Provider<DailySessionRepository> bindDailySessionRepositoryProvider;

    private Provider<PuzzleRewardDataStore> providePuzzleRewardDataStoreProvider;

    private Provider<PuzzleRewardRepository> providePuzzleRewardRepositoryProvider;

    private Provider<SpeechAnalyzer> speechAnalyzerProvider;

    private Provider<SpeechClassifier> speechClassifierProvider;

    private Provider<SpeechRepositoryImpl> speechRepositoryImplProvider;

    private Provider<SpeechRepository> bindSpeechRepositoryProvider;

    private Provider<TestingResultDao> provideTestingResultDaoProvider;

    private Provider<TestingResultRepositoryImpl> testingResultRepositoryImplProvider;

    private Provider<TestingResultRepository> bindTestingResultRepositoryProvider;

    private Provider<TextToSpeechManager> textToSpeechManagerProvider;

    private SingletonCImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.provideAppDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<AppDatabase>(singletonCImpl, 1));
      this.providePendingSessionDaoProvider = DoubleCheck.provider(new SwitchingProvider<PendingSessionDao>(singletonCImpl, 0));
      this.provideFirebaseFirestoreProvider = DoubleCheck.provider(new SwitchingProvider<FirebaseFirestore>(singletonCImpl, 2));
      this.provideFirebaseAuthProvider = DoubleCheck.provider(new SwitchingProvider<FirebaseAuth>(singletonCImpl, 4));
      this.provideFirebaseStorageProvider = DoubleCheck.provider(new SwitchingProvider<FirebaseStorage>(singletonCImpl, 5));
      this.firebaseAuthRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<FirebaseAuthRepository>(singletonCImpl, 3));
      this.exerciseRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<ExerciseRepositoryImpl>(singletonCImpl, 6));
      this.materiWicaraRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<MateriWicaraRepositoryImpl>(singletonCImpl, 7));
      this.audioRecorderManagerProvider = DoubleCheck.provider(new SwitchingProvider<AudioRecorderManager>(singletonCImpl, 8));
      this.audioPlayerManagerProvider = DoubleCheck.provider(new SwitchingProvider<AudioPlayerManager>(singletonCImpl, 9));
      this.dailySessionRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 10);
      this.bindDailySessionRepositoryProvider = DoubleCheck.provider((Provider) dailySessionRepositoryImplProvider);
      this.providePuzzleRewardDataStoreProvider = DoubleCheck.provider(new SwitchingProvider<PuzzleRewardDataStore>(singletonCImpl, 12));
      this.providePuzzleRewardRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<PuzzleRewardRepository>(singletonCImpl, 11));
      this.speechAnalyzerProvider = DoubleCheck.provider(new SwitchingProvider<SpeechAnalyzer>(singletonCImpl, 14));
      this.speechClassifierProvider = DoubleCheck.provider(new SwitchingProvider<SpeechClassifier>(singletonCImpl, 15));
      this.speechRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 13);
      this.bindSpeechRepositoryProvider = DoubleCheck.provider((Provider) speechRepositoryImplProvider);
      this.provideTestingResultDaoProvider = DoubleCheck.provider(new SwitchingProvider<TestingResultDao>(singletonCImpl, 17));
      this.testingResultRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 16);
      this.bindTestingResultRepositoryProvider = DoubleCheck.provider((Provider) testingResultRepositoryImplProvider);
      this.textToSpeechManagerProvider = DoubleCheck.provider(new SwitchingProvider<TextToSpeechManager>(singletonCImpl, 18));
    }

    @Override
    public void injectSpeechTherapyApplication(SpeechTherapyApplication speechTherapyApplication) {
    }

    @Override
    public PendingSessionDao pendingSessionDao() {
      return providePendingSessionDaoProvider.get();
    }

    @Override
    public FirebaseFirestore firestore() {
      return provideFirebaseFirestoreProvider.get();
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return ImmutableSet.<Boolean>of();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(singletonCImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(singletonCImpl);
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.tunawicara.app.data.local.room.dao.PendingSessionDao 
          return (T) DatabaseModule_ProvidePendingSessionDaoFactory.providePendingSessionDao(singletonCImpl.provideAppDatabaseProvider.get());

          case 1: // com.tunawicara.app.data.local.room.AppDatabase 
          return (T) DatabaseModule_ProvideAppDatabaseFactory.provideAppDatabase(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 2: // com.google.firebase.firestore.FirebaseFirestore 
          return (T) FirebaseModule_ProvideFirebaseFirestoreFactory.provideFirebaseFirestore();

          case 3: // com.tunawicara.app.data.repository.FirebaseAuthRepository 
          return (T) new FirebaseAuthRepository(singletonCImpl.provideFirebaseAuthProvider.get(), singletonCImpl.provideFirebaseFirestoreProvider.get(), singletonCImpl.provideFirebaseStorageProvider.get());

          case 4: // com.google.firebase.auth.FirebaseAuth 
          return (T) FirebaseModule_ProvideFirebaseAuthFactory.provideFirebaseAuth();

          case 5: // com.google.firebase.storage.FirebaseStorage 
          return (T) FirebaseModule_ProvideFirebaseStorageFactory.provideFirebaseStorage();

          case 6: // com.tunawicara.app.data.repository.ExerciseRepositoryImpl 
          return (T) new ExerciseRepositoryImpl(singletonCImpl.provideFirebaseFirestoreProvider.get());

          case 7: // com.tunawicara.app.data.repository.MateriWicaraRepositoryImpl 
          return (T) new MateriWicaraRepositoryImpl(singletonCImpl.provideFirebaseFirestoreProvider.get());

          case 8: // com.tunawicara.app.data.audio.AudioRecorderManager 
          return (T) new AudioRecorderManager(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 9: // com.tunawicara.app.data.audio.AudioPlayerManager 
          return (T) new AudioPlayerManager(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 10: // com.tunawicara.app.data.repository.DailySessionRepositoryImpl 
          return (T) new DailySessionRepositoryImpl(singletonCImpl.provideFirebaseFirestoreProvider.get(), singletonCImpl.providePendingSessionDaoProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 11: // com.tunawicara.app.domain.repository.PuzzleRewardRepository 
          return (T) PuzzleRewardModule_ProvidePuzzleRewardRepositoryFactory.providePuzzleRewardRepository(singletonCImpl.providePuzzleRewardDataStoreProvider.get());

          case 12: // com.tunawicara.app.data.local.PuzzleRewardDataStore 
          return (T) PuzzleRewardModule_ProvidePuzzleRewardDataStoreFactory.providePuzzleRewardDataStore(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 13: // com.tunawicara.app.data.repository.SpeechRepositoryImpl 
          return (T) new SpeechRepositoryImpl(singletonCImpl.speechAnalyzerProvider.get(), singletonCImpl.audioRecorderManagerProvider.get(), singletonCImpl.speechClassifierProvider.get());

          case 14: // com.tunawicara.app.data.audio.SpeechAnalyzer 
          return (T) new SpeechAnalyzer(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 15: // com.tunawicara.app.data.audio.SpeechClassifier 
          return (T) new SpeechClassifier(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 16: // com.tunawicara.app.data.repository.TestingResultRepositoryImpl 
          return (T) new TestingResultRepositoryImpl(singletonCImpl.provideTestingResultDaoProvider.get(), singletonCImpl.provideFirebaseFirestoreProvider.get());

          case 17: // com.tunawicara.app.data.local.room.dao.TestingResultDao 
          return (T) DatabaseModule_ProvideTestingResultDaoFactory.provideTestingResultDao(singletonCImpl.provideAppDatabaseProvider.get());

          case 18: // com.tunawicara.app.data.audio.TextToSpeechManager 
          return (T) new TextToSpeechManager(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
