package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.threads.ThreadCardPlayback;
import Ptilopsis.threads.ThreadFunction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.Collections;
import java.util.List;

public final class LoneTrailThreadEffect implements ThreadFunction {
    private final ThreadCardPlayback playback = new ThreadCardPlayback();

    @Override
    public LoneTrailThreadEffect copy() {
        return new LoneTrailThreadEffect();
    }

    @Override
    public String getDisplayName() {
        return Effect.LONE_TRAIL.getDisplayName();
    }

    @Override
    public List<AbstractCard> makePreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.LONE_TRAIL, 1));
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.LONE_TRAIL_RELEASE, 30));
    }

    @Override
    public void atEndOfTurn(AbstractPlayer player) {
        this.playback.play(player, makePreviewCards());
    }

    @Override
    public void triggerDestructEffect(AbstractPlayer player) {
        this.playback.playDestruction(player, makeDestructPreviewCards());
    }
}
