package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.threads.ThreadCardPlayback;
import Ptilopsis.threads.ThreadFunction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.Collections;
import java.util.List;

public final class ResonanceDeviceThreadEffect implements ThreadFunction {
    private final ThreadCardPlayback playback = new ThreadCardPlayback();

    @Override
    public ResonanceDeviceThreadEffect copy() {
        return new ResonanceDeviceThreadEffect();
    }

    @Override
    public String getDisplayName() {
        return Effect.RESONANCE_PULSE.getDisplayName();
    }

    @Override
    public List<AbstractCard> makePreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.RESONANCE_PULSE, 3));
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.RESONANCE_RELEASE, 12));
    }

    @Override
    public boolean runsOnCardPlay() {
        return true;
    }

    @Override
    public void onCardPlayed(AbstractPlayer player, AbstractCard card, int cardsPlayedThisTurn) {
        if (!card.isInAutoplay && !card.purgeOnUse) {
            this.playback.playTriggered(player, makePreviewCards());
        }
    }

    @Override
    public void triggerDestructEffect(AbstractPlayer player) {
        this.playback.playDestruction(player, makeDestructPreviewCards());
    }
}
