package Ptilopsis.cards;

import com.megacrit.cardcrawl.cards.AbstractCard;

public final class CardCostOrder {
    private CardCostOrder() {
    }

    public static int effectiveCost(AbstractCard card) {
        if (card.costForTurn >= 0) {
            return card.costForTurn;
        }
        return card.cost >= 0 ? card.cost : Integer.MAX_VALUE;
    }
}
