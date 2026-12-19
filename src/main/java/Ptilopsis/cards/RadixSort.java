package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class RadixSort extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RadixSort.class.getSimpleName());

    public RadixSort() {
        super(ID, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 3;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void applyPowers() {
        calculateWithDistinctCosts(null);
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        calculateWithDistinctCosts(monster);
    }

    private void calculateWithDistinctCosts(AbstractMonster monster) {
        AbstractPlayer player = AbstractDungeon.player;
        if (player == null || !CombatCardCounter.isCombatActive()) {
            this.damage = this.baseDamage;
            this.isDamageModified = false;
            return;
        }

        int distinct = DrawPileOrder.countDistinctCosts(player.drawPile.group, CardCostOrder::effectiveCost);
        int originalDamage = this.baseDamage;
        try {
            this.baseDamage += distinct * this.magicNumber;
            if (monster == null) {
                super.applyPowers();
            } else {
                super.calculateCardDamage(monster);
            }
            this.isDamageModified |= this.damage != originalDamage;
        } finally {
            this.baseDamage = originalDamage;
        }
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AttackEffect.SLASH_DIAGONAL);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
            upgradeMagicNumber(1);
        }
    }
}
