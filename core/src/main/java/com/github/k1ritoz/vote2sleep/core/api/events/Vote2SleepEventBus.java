package com.github.k1ritoz.vote2sleep.core.api.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class Vote2SleepEventBus {
    private final List<Consumer<PreSleepVoteEvent>> preSleepVoteListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<SleepVoteEvent>> sleepVoteListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<SleepVoteRemovedEvent>> sleepVoteRemovedListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<PreNightSkipEvent>> preNightSkipListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<NightSkipEvent>> nightSkipListeners = new CopyOnWriteArrayList<>();

    public void onPreSleepVote(Consumer<PreSleepVoteEvent> listener) { preSleepVoteListeners.add(listener); }
    public void onSleepVote(Consumer<SleepVoteEvent> listener) { sleepVoteListeners.add(listener); }
    public void onSleepVoteRemoved(Consumer<SleepVoteRemovedEvent> listener) { sleepVoteRemovedListeners.add(listener); }
    public void onPreNightSkip(Consumer<PreNightSkipEvent> listener) { preNightSkipListeners.add(listener); }
    public void onNightSkip(Consumer<NightSkipEvent> listener) { nightSkipListeners.add(listener); }

    public void post(PreSleepVoteEvent event) { preSleepVoteListeners.forEach(l -> l.accept(event)); }
    public void post(SleepVoteEvent event) { sleepVoteListeners.forEach(l -> l.accept(event)); }
    public void post(SleepVoteRemovedEvent event) { sleepVoteRemovedListeners.forEach(l -> l.accept(event)); }
    public void post(PreNightSkipEvent event) { preNightSkipListeners.forEach(l -> l.accept(event)); }
    public void post(NightSkipEvent event) { nightSkipListeners.forEach(l -> l.accept(event)); }

    public void clear() {
        preSleepVoteListeners.clear();
        sleepVoteListeners.clear();
        sleepVoteRemovedListeners.clear();
        preNightSkipListeners.clear();
        nightSkipListeners.clear();
    }
}
