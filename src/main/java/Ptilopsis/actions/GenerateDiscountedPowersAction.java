package Ptilopsis.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import java.util.List;

public final class GenerateDiscountedPowersAction extends AbstractGameAction {
    public GenerateDiscountedPowersAction(AbstractPlayer player, int count) {
        this.source = player;
        this.amount = count;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        if (this.source == null || this.source.isDeadOrEscaped()) { return; }
        List<AbstractCard> candidates = CombatCardPool.collect(card -> card.type == AbstractCard.CardType.POWER);
        if (candidates.isEmpty()) { return; }
        for (int i = 0; i < this.amount; i++) {
            AbstractCard card = candidates.get(AbstractDungeon.cardRandomRng.random(candidates.size() - 1)).makeCopy();
            if (card.cost >= 0) {
                card.modifyCostForCombat(-1);
            }
            addToTop(new MakeTempCardInDrawPileAction(card, 1, true, true));
        }
    }
}
