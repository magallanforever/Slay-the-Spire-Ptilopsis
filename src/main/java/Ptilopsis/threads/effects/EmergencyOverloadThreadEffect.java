package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.threads.ThreadFunction;
import Ptilopsis.threads.ThreadCardPlayback;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.Collections;
import java.util.List;

public final class EmergencyOverloadThreadEffect implements ThreadFunction {
    private final String name;
    private final int blockPerEnemy;
    private final ThreadCardPlayback playback = new ThreadCardPlayback();

    public EmergencyOverloadThreadEffect(String name, int blockPerEnemy) {
        this.name = name;
        this.blockPerEnemy = blockPerEnemy;
    }

    @Override
    public EmergencyOverloadThreadEffect copy() {
        return new EmergencyOverloadThreadEffect(this.name, this.blockPerEnemy);
    }

    @Override public String getDisplayName() { return this.name; }
    @Override public boolean runsOnCardPlay() { return true; }

    @Override
    public List<AbstractCard> makeConstructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(ThreadEffectCard.Effect.ENEMY_GUARD, this.blockPerEnemy));
    }

    @Override
    public List<AbstractCard> makePreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(ThreadEffectCard.Effect.OVERLOAD_DISCARD, 1));
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(ThreadEffectCard.Effect.OVERLOAD_DRAW, 2));
    }

    @Override
    public void onConstruct(AbstractPlayer player) {
        this.playback.play(player, makeConstructPreviewCards());
    }

    @Override
    public void onCardPlayed(AbstractPlayer player, AbstractCard card, int cardsPlayedThisTurn) {
        if (cardsPlayedThisTurn == 3) {
            this.playback.playTriggered(player, makePreviewCards());
        }
    }

    @Override
    public void triggerDestructEffect(AbstractPlayer player) {
        this.playback.playDestruction(player, makeDestructPreviewCards());
    }

    @Override
    public boolean isReplayPending(AbstractPlayer player) {
        return this.playback.isPending(player);
    }
}
