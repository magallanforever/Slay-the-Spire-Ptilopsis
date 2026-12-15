package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.threads.ThreadCardPlayback;
import Ptilopsis.threads.ThreadFunction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.Collections;
import java.util.List;

public final class ScorchedEarthThreadEffect implements ThreadFunction {
    private final boolean upgraded;
    private final ThreadCardPlayback playback = new ThreadCardPlayback();

    public ScorchedEarthThreadEffect(boolean upgraded) {
        this.upgraded = upgraded;
    }

    @Override
    public ScorchedEarthThreadEffect copy() {
        return new ScorchedEarthThreadEffect(this.upgraded);
    }

    @Override
    public String getDisplayName() {
        return Effect.SCORCHED_EARTH.getDisplayName() + (this.upgraded ? "+" : "");
    }

    @Override
    public List<AbstractCard> makePreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.SCORCHED_EARTH, this.upgraded ? 9 : 6));
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(Effect.SCORCHED_EARTH_RELEASE, this.upgraded ? 18 : 12));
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
