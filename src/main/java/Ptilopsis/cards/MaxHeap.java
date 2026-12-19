package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class MaxHeap extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(MaxHeap.class.getSimpleName());

    public MaxHeap() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        int discount = this.magicNumber;
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                if (!player.drawPile.isEmpty()) {
                    DrawPileOrder.sortDescending(player.drawPile.group, CardCostOrder::effectiveCost);
                    player.drawPile.applyPowers();
                }
                addToTop(new DrawCardAction(1, new DiscountDrawnCard(discount)));
                this.isDone = true;
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(0);
            upgradeMagicNumber(1);
        }
    }

    private static final class DiscountDrawnCard extends AbstractGameAction {
        private DiscountDrawnCard(int discount) {
            this.amount = discount;
        }

        @Override
        public void update() {
            // The native draw follow-up also runs after a reshuffle or a blocked draw.
            if (!DrawCardAction.drawnCards.isEmpty()) {
                AbstractCard card = DrawCardAction.drawnCards.get(0);
                if (card.costForTurn >= 0) {
                    card.setCostForTurn(Math.max(0, card.costForTurn - this.amount));
                }
            }
            this.isDone = true;
        }
    }
}
