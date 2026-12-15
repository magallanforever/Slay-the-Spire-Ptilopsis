package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.Collections;
import java.util.List;

public final class OfflineThreadEffect extends CardThreadFunction {
    private final String displayName;
    private final int blockOnDestruct;
    private boolean destroyed;

    public OfflineThreadEffect(String displayName, List<AbstractCard> selectedCards, int blockOnDestruct) {
        super(selectedCards);
        this.blockOnDestruct = blockOnDestruct;
        this.displayName = displayName;
    }

    private OfflineThreadEffect(OfflineThreadEffect source) {
        super(source);
        this.displayName = source.displayName;
        this.blockOnDestruct = source.blockOnDestruct;
    }

    @Override
    public OfflineThreadEffect copy() {
        return new OfflineThreadEffect(this);
    }

    @Override
    public String getDisplayName() {
        return this.displayName;
    }

    @Override
    public void atEndOfTurn(AbstractPlayer player) {
        if (!this.destroyed) {
            super.atEndOfTurn(player);
        }
    }

    @Override
    public void onDestruct(AbstractPlayer player) {
        if (this.destroyed) {
            return;
        }
        triggerDestructEffect(player);
        this.destroyed = true;
        clearStoredCards();
    }

    @Override
    public void triggerDestructEffect(AbstractPlayer player) {
        if (this.destroyed) {
            return;
        }
        this.playback.playDestruction(player, makeDestructPreviewCards());
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(new ThreadEffectCard(ThreadEffectCard.Effect.GUARD, this.blockOnDestruct));
    }
}
