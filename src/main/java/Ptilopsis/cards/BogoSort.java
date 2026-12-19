package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.random.Random;

public class BogoSort extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(BogoSort.class.getSimpleName());

    public BogoSort() {
        super(ID, 2, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.ALL_ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new DrawPileAction(player) {
            @Override
            protected void updatePile() {
                this.isDone = true;
                if (this.drawPile.isEmpty()) { return; }
                shuffle(this.drawPile);
                this.drawPile.applyPowers();
                int inversions = DrawPileOrder.countInversions(this.drawPile.group, CardCostOrder::effectiveCost);
                if (inversions > 0) {
                    // Resolve Block first. Both amounts use the raw count, without card stat modifiers.
                    addToTop(new DamageAllEnemiesAction(this.player, DamageInfo.createDamageMatrix(inversions, true),
                            DamageInfo.DamageType.THORNS, AttackEffect.BLUNT_LIGHT));
                    addToTop(new GainBlockAction(this.player, this.player, inversions));
                }
            }
        });
    }

    private static void shuffle(CardGroup drawPile) {
        if (AbstractDungeon.shuffleRng != null) {
            drawPile.shuffle(AbstractDungeon.shuffleRng);
            return;
        }
        // The native no-argument overload also reads shuffleRng in desktop-1.0.
        AbstractDungeon.shuffleRng = new Random();
        try {
            drawPile.shuffle();
        } finally {
            AbstractDungeon.shuffleRng = null;
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(1);
        }
    }
}
