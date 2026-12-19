package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.MasterTheoremPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class BranchPruning extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(BranchPruning.class.getSimpleName());

    public BranchPruning() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 3;
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        if (monster == null) {
            super.applyPowers();
            return;
        }
        AbstractPower theorem = monster.getPower(MasterTheoremPower.POWER_ID);
        int originalDamage = this.baseDamage;
        if (theorem != null && theorem.amount > 0) {
            this.baseDamage = (int) Math.min(Integer.MAX_VALUE, (long) originalDamage + theorem.amount);
        }
        try {
            super.calculateCardDamage(monster);
            this.isDamageModified |= this.damage != originalDamage;
        } finally {
            this.baseDamage = originalDamage;
        }
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(2);
        }
    }
}
