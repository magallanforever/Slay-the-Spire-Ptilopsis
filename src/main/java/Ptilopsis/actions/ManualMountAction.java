package Ptilopsis.actions;

import Ptilopsis.threads.ThreadOrb;
import Ptilopsis.threads.effects.CardThreadFunction;
import Ptilopsis.ui.ThreadUiText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.ui.panels.EnergyPanel;
import java.util.List;

public final class ManualMountAction extends SelectHandCardsAction {
    private final ThreadOrb orb;

    public ManualMountAction(AbstractPlayer player, ThreadOrb orb) {
        super(player);
        this.orb = orb;
    }

    @Override
    protected int selectionLimit() {
        return canMount() ? 1 : 0;
    }

    @Override
    protected String selectionPrompt() {
        return ThreadUiText.selectCardPrompt(ThreadOrb.MANUAL_MOUNT_COST);
    }

    @Override
    protected void onSelectionOpened() {
        CardCrawlGame.sound.play("UI_CLICK_1");
    }

    @Override
    protected void onCardsSelected(List<AbstractCard> selected) {
        for (AbstractCard card : selected) {
            if (!this.player.hand.contains(card)) {
                this.player.hand.addToTop(card);
            }
        }
        if (selected.size() == 1 && canMount()) {
            CardThreadFunction function = new CardThreadFunction(selected.get(0));
            this.player.energy.use(ThreadOrb.MANUAL_MOUNT_COST);
            this.orb.mount(function, this.player);
        }
    }

    private boolean canMount() {
        return !this.player.endTurnQueued && !this.player.isEndingTurn
                && this.player.orbs.contains(this.orb) && this.orb.isMutable() && this.orb.isEmpty()
                && EnergyPanel.totalCount >= ThreadOrb.MANUAL_MOUNT_COST;
    }
}
