package org.thoughtcrime.securesms.stories.viewer

import android.app.Application
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import io.reactivex.rxjava3.schedulers.TestScheduler
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.blurhash.BlurHash
import org.thoughtcrime.securesms.database.model.MmsMessageRecord
import org.thoughtcrime.securesms.recipients.RecipientId
import org.thoughtcrime.securesms.stories.StoryTextPostModel
import org.thoughtcrime.securesms.stories.StoryViewerArgs

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class StoryViewerViewModelTest {
  private val testScheduler = TestScheduler()
  private val repository = mockk<StoryViewerRepository>()

  @Before
  fun setUp() {
    RxJavaPlugins.setInitComputationSchedulerHandler { testScheduler }
    RxJavaPlugins.setComputationSchedulerHandler { testScheduler }

    every { repository.getFirstStory(any(), any()) } returns Single.just(mockk())
  }

  @After
  fun tearDown() {
    RxJavaPlugins.reset()
  }

  @Test
  fun `Given a list of recipients, when I initialize, then I expect the list`() {
    // GIVEN
    val injectedStories: List<RecipientId> = (6L..10L).map(RecipientId::from)

    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = injectedStories.first(),
        isInHiddenStoryMode = false,
        recipientIds = injectedStories
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // THEN
    verify(exactly = 0) { repository.getStories(any(), any()) }
    assertEquals(injectedStories, testSubject.stateSnapshot.pages)
  }

  @Test
  fun `Given five stories, when I initialize with story 2, then I expect to be on the right page`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = RecipientId.from(2L)
    every { repository.getStories(any(), any()) } returns Single.just(stories)

    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testScheduler.triggerActions()

    // THEN
    val expectedStartIndex = testSubject.stateSnapshot.pages.indexOf(startStory)
    val actualStartIndex = testSubject.stateSnapshot.page

    assertEquals(expectedStartIndex, actualStartIndex)
  }

  @Test
  fun `Given five stories and am on 1, when I onGoToNext, then I expect to go to 2`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = RecipientId.from(1L)
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.onGoToNext(RecipientId.from(1L))
    testScheduler.triggerActions()

    // THEN
    val expectedIndex = 1
    val actualIndex = testSubject.stateSnapshot.page

    assertEquals(expectedIndex, actualIndex)
  }

  @Test
  fun `Given five stories and am on last, when I onGoToNext, then I expect to go to size`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = stories.last()
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.onGoToNext(startStory)
    testScheduler.triggerActions()

    // THEN
    val expectedIndex = stories.size
    val actualIndex = testSubject.stateSnapshot.page

    assertEquals(expectedIndex, actualIndex)
  }

  @Test
  fun `Given five stories and am on last, when I onGoToPrevious, then I expect to go to last - 1`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = stories.last()
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.onGoToPrevious(startStory)
    testScheduler.triggerActions()

    // THEN
    val expectedIndex = stories.lastIndex - 1
    val actualIndex = testSubject.stateSnapshot.page

    assertEquals(expectedIndex, actualIndex)
  }

  @Test
  fun `Given five stories and am on first, when I onGoToPrevious, then I expect stay at 0`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = stories.first()
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.onGoToPrevious(startStory)
    testScheduler.triggerActions()

    // THEN
    val expectedIndex = 0
    val actualIndex = testSubject.stateSnapshot.page

    assertEquals(expectedIndex, actualIndex)
  }

  @Test
  fun `Given five stories and am on first, when I setSelectedPage, then I expect to go to the page I selected`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val startStory = stories.first()
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = startStory,
        isInHiddenStoryMode = false
      ),
      repository
    )
    testScheduler.triggerActions()

    // WHEN
    testSubject.setSelectedPage(2)
    testScheduler.triggerActions()

    // THEN
    val expectedIndex = 2
    val actualIndex = testSubject.stateSnapshot.page

    assertEquals(expectedIndex, actualIndex)
  }

  // Load State Management Tests
  @Test
  fun `Given initial state, when load state is queried, then content and crossfader are not ready`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    val loadState = testSubject.loadState.blockingFirst()

    // THEN
    assertFalse(loadState.isContentReady)
    assertFalse(loadState.isCrossfaderReady)
    assertFalse(loadState.isReady())
  }

  @Test
  fun `Given initial state, when setContentIsReady is called, then content is ready but overall is not`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setContentIsReady()
    testScheduler.triggerActions()
    val loadState = testSubject.loadState.blockingFirst()

    // THEN
    assertTrue(loadState.isContentReady)
    assertFalse(loadState.isCrossfaderReady)
    assertFalse(loadState.isReady())
  }

  @Test
  fun `Given initial state, when setCrossfaderIsReady is called, then crossfader is ready but overall is not`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setCrossfaderIsReady(true)
    testScheduler.triggerActions()
    val loadState = testSubject.loadState.blockingFirst()

    // THEN
    assertFalse(loadState.isContentReady)
    assertTrue(loadState.isCrossfaderReady)
    assertFalse(loadState.isReady())
  }

  @Test
  fun `Given initial state, when both content and crossfader are ready, then overall state is ready`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setContentIsReady()
    testSubject.setCrossfaderIsReady(true)
    testScheduler.triggerActions()
    val loadState = testSubject.loadState.blockingFirst()

    // THEN
    assertTrue(loadState.isContentReady)
    assertTrue(loadState.isCrossfaderReady)
    assertTrue(loadState.isReady())
  }

  @Test
  fun `Given crossfader is ready, when setCrossfaderIsReady false is called, then it becomes not ready`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.setCrossfaderIsReady(true)
    testScheduler.triggerActions()

    // WHEN
    testSubject.setCrossfaderIsReady(false)
    testScheduler.triggerActions()
    val loadState = testSubject.loadState.blockingFirst()

    // THEN
    assertFalse(loadState.isCrossfaderReady)
  }

  // Crossfade State Management Tests
  @Test
  fun `Given initial state with image URI, when state is queried, then crossfade source is ImageUri`() {
    // GIVEN
    val uri = mockk<Uri>()
    val blur = mockk<BlurHash>()

    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false,
        storyThumbUri = uri,
        storyThumbBlur = blur
      ),
      repository
    )

    // THEN
    val crossfadeSource = testSubject.stateSnapshot.crossfadeSource
    assertTrue(crossfadeSource is StoryViewerState.CrossfadeSource.ImageUri)
    assertEquals(uri, (crossfadeSource as StoryViewerState.CrossfadeSource.ImageUri).imageUri)
    assertEquals(blur, crossfadeSource.imageBlur)
  }

  @Test
  fun `Given initial state with text model, when state is queried, then crossfade source is TextModel`() {
    // GIVEN
    val textModel = mockk<StoryTextPostModel>()

    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false,
        storyThumbTextModel = textModel
      ),
      repository
    )

    // THEN
    val crossfadeSource = testSubject.stateSnapshot.crossfadeSource
    assertTrue(crossfadeSource is StoryViewerState.CrossfadeSource.TextModel)
    assertEquals(textModel, (crossfadeSource as StoryViewerState.CrossfadeSource.TextModel).storyTextPostModel)
  }

  @Test
  fun `Given initial state without thumb, when state is queried, then crossfade source is None`() {
    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // THEN
    val crossfadeSource = testSubject.stateSnapshot.crossfadeSource
    assertTrue(crossfadeSource is StoryViewerState.CrossfadeSource.None)
  }

  @Test
  fun `Given initial state, when setCrossfadeTarget is called, then crossfade target is set`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )
    val messageRecord = mockk<MmsMessageRecord>()

    // WHEN
    testSubject.setCrossfadeTarget(messageRecord)
    testScheduler.triggerActions()

    // THEN
    val crossfadeTarget = testSubject.stateSnapshot.crossfadeTarget
    assertNotNull(crossfadeTarget)
    assertTrue(crossfadeTarget is StoryViewerState.CrossfadeTarget.Record)
    assertEquals(messageRecord, (crossfadeTarget as StoryViewerState.CrossfadeTarget.Record).messageRecord)
  }

  @Test
  fun `Given state from notification, when initialized, then skipCrossfade is true`() {
    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false,
        isFromNotification = true
      ),
      repository
    )

    // THEN
    assertTrue(testSubject.stateSnapshot.skipCrossfade)
  }

  @Test
  fun `Given state from quote, when initialized, then skipCrossfade is true`() {
    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false,
        isFromQuote = true
      ),
      repository
    )

    // THEN
    assertTrue(testSubject.stateSnapshot.skipCrossfade)
  }

  // Initial State Consumption Tests
  @Test
  fun `Given initial state, when hasConsumedInitialState is queried, then it is false`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // THEN
    assertFalse(testSubject.hasConsumedInitialState)
  }

  @Test
  fun `Given initial state, when consumeInitialState is called, then hasConsumedInitialState is true`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.consumeInitialState()

    // THEN
    assertTrue(testSubject.hasConsumedInitialState)
  }

  // Hidden Recipients Management Tests
  @Test
  fun `Given initial state, when getHidden is called, then it returns empty set`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    val hidden = testSubject.getHidden()

    // THEN
    assertTrue(hidden.isEmpty())
  }

  @Test
  fun `Given stories, when addHiddenAndRefresh is called, then hidden recipients are excluded`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val hiddenRecipient = RecipientId.from(3L)
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.addHiddenAndRefresh(setOf(hiddenRecipient))
    testScheduler.triggerActions()

    // THEN
    val hidden = testSubject.getHidden()
    assertTrue(hidden.contains(hiddenRecipient))
    assertEquals(1, hidden.size)
  }

  @Test
  fun `Given recipient list with hidden recipients, when initialized, then hidden recipients are not in pages`() {
    // GIVEN
    val allStories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    val hiddenRecipient = RecipientId.from(3L)

    // WHEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false,
        recipientIds = allStories
      ),
      repository
    )
    testSubject.addHiddenAndRefresh(setOf(hiddenRecipient))
    testScheduler.triggerActions()

    // THEN
    val pages = testSubject.stateSnapshot.pages
    assertFalse(pages.contains(hiddenRecipient))
  }

  // Scroll State Management Tests
  @Test
  fun `Given initial state, when setIsScrolling is called with true, then isScrolling is true`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsScrolling(true)

    // THEN
    assertEquals(true, testSubject.isScrolling.value)
  }

  @Test
  fun `Given initial state, when setIsScrolling is called with false, then isScrolling is false`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsScrolling(false)

    // THEN
    assertEquals(false, testSubject.isScrolling.value)
  }

  @Test
  fun `Given initial state, when setIsChildScrolling is called with true, then isChildScrolling emits true`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsChildScrolling(true)

    // THEN
    val isChildScrolling = testSubject.isChildScrolling.blockingFirst()
    assertTrue(isChildScrolling)
  }

  @Test
  fun `Given initial state, when setIsChildScrolling is called with false, then isChildScrolling emits false`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsChildScrolling(false)

    // THEN
    val isChildScrolling = testSubject.isChildScrolling.blockingFirst()
    assertFalse(isChildScrolling)
  }

  // First Time Navigation State Tests
  @Test
  fun `Given initial state, when setIsDisplayingFirstTimeNavigation is called with true, then it emits true`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsDisplayingFirstTimeNavigation(true)

    // THEN
    val isDisplaying = testSubject.isFirstTimeNavigationShowing.blockingFirst()
    assertTrue(isDisplaying)
  }

  @Test
  fun `Given initial state, when setIsDisplayingFirstTimeNavigation is called with false, then it emits false`() {
    // GIVEN
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.setIsDisplayingFirstTimeNavigation(false)

    // THEN
    val isDisplaying = testSubject.isFirstTimeNavigationShowing.blockingFirst()
    assertFalse(isDisplaying)
  }

  // Previous Page Tracking Tests
  @Test
  fun `Given on page 0, when navigating to page 2, then previousPage is 0`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = stories.first(),
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()

    // WHEN
    testSubject.setSelectedPage(2)
    testScheduler.triggerActions()

    // THEN
    assertEquals(0, testSubject.stateSnapshot.previousPage)
    assertEquals(2, testSubject.stateSnapshot.page)
  }

  @Test
  fun `Given on page 2, when navigating to page 4, then previousPage is 2`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = stories.first(),
        isInHiddenStoryMode = false
      ),
      repository
    )
    testSubject.refresh()
    testScheduler.triggerActions()
    testSubject.setSelectedPage(2)
    testScheduler.triggerActions()

    // WHEN
    testSubject.setSelectedPage(4)
    testScheduler.triggerActions()

    // THEN
    assertEquals(2, testSubject.stateSnapshot.previousPage)
    assertEquals(4, testSubject.stateSnapshot.page)
  }

  // No Posts State Test
  @Test
  fun `Given empty stories, when refresh is called, then noPosts is true`() {
    // GIVEN
    every { repository.getStories(any(), any()) } returns Single.just(emptyList())
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.refresh()
    testScheduler.triggerActions()

    // THEN
    assertTrue(testSubject.stateSnapshot.noPosts)
    assertTrue(testSubject.stateSnapshot.pages.isEmpty())
  }

  @Test
  fun `Given stories exist, when refresh is called, then noPosts is false`() {
    // GIVEN
    val stories: List<RecipientId> = (1L..5L).map(RecipientId::from)
    every { repository.getStories(any(), any()) } returns Single.just(stories)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = RecipientId.from(1L),
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    testSubject.refresh()
    testScheduler.triggerActions()

    // THEN
    assertFalse(testSubject.stateSnapshot.noPosts)
    assertEquals(stories, testSubject.stateSnapshot.pages)
  }

  // Initial RecipientId Test
  @Test
  fun `Given story viewer args with recipientId, when getInitialRecipientId is called, then it returns the correct id`() {
    // GIVEN
    val expectedRecipientId = RecipientId.from(42L)
    val testSubject = StoryViewerViewModel(
      StoryViewerArgs(
        recipientId = expectedRecipientId,
        isInHiddenStoryMode = false
      ),
      repository
    )

    // WHEN
    val actualRecipientId = testSubject.getInitialRecipientId()

    // THEN
    assertEquals(expectedRecipientId, actualRecipientId)
  }
}
