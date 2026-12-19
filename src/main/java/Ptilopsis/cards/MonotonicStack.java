package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class MonotonicStack extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(MonotonicStack.class.getSimpleName());

    public MonotonicStack() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 3;
        this.magicNumber = this.baseMagicNumber = 2;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        addToBot(new DrawCardAction(1, new ContinueDrawing(player, this.magicNumber)));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
            upgradeMagicNumber(1);
        }
    }

    private static final class ContinueDrawing extends AbstractGameAction {
        private final AbstractPlayer player;

        private ContinueDrawing(AbstractPlayer player, int remaining) {
            this.player = player;
            this.amount = remaining;
        }

        @Override
        public void update() {
            this.isDone = true;
            // The native follow-up runs after the actual draw, including any initial reshuffle.
            if (this.amount <= 0 || DrawCardAction.drawnCards.isEmpty() || this.player.drawPile.isEmpty()) {
                return;
            }
            AbstractCard drawn = DrawCardAction.drawnCards.get(0);
            AbstractCard next = this.player.drawPile.getTopCard();
            if (DrawPileOrder.isNondecreasing(drawn, next, CardCostOrder::effectiveCost)) {
                addToTop(new DrawCardAction(1, new ContinueDrawing(this.player, this.amount - 1)));
            }
        }
    }
}
