package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class DistributedStrike extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(DistributedStrike.class.getSimpleName());

    public DistributedStrike() {
        super(ID, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 3;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void applyPowers() {
        super.applyPowers();
        refreshHitCount();
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        super.calculateCardDamage(monster);
        refreshHitCount();
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        refreshHitCount();
        for (int i = 0; i < this.magicNumber; i++) {
            dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        }
    }

    private void refreshHitCount() {
        this.magicNumber = this.baseMagicNumber + CombatCardCounter.powersPlayedThisCombat();
        this.isMagicNumberModified = this.magicNumber != this.baseMagicNumber;
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
        }
    }
}
