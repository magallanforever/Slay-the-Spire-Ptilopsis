package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.DrawPileTransfer;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class BinarySearch extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(BinarySearch.class.getSimpleName());

    public BinarySearch() {
        super(ID, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 4;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                boolean ordered = !player.drawPile.isEmpty()
                        && DrawPileOrder.isSortedAscending(player.drawPile.group, CardCostOrder::effectiveCost);
                int lowestIndex = DrawPileOrder.findLowestCostIndexFromTop(
                        player.drawPile.group, CardCostOrder::effectiveCost);
                if (lowestIndex >= 0) {
                    DrawPileTransfer.takeCard(player, player.drawPile.group.get(lowestIndex));
                }
                if (ordered) {
                    addToTop(new GainEnergyAction(1));
                    addToTop(new DrawCardAction(player, 1));
                }
                this.isDone = true;
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
        }
    }
}
