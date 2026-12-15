package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.MasterTheoremPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class ChainInjection extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(ChainInjection.class.getSimpleName());

    public ChainInjection() {
        super(ID, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 8;
        this.magicNumber = this.baseMagicNumber = 4;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        AbstractPower theorem = monster.getPower(MasterTheoremPower.POWER_ID);
        boolean spread = theorem != null && theorem.amount > 0;
        dealDamage(player, monster, AttackEffect.SLASH_DIAGONAL);
        if (spread) {
            applyMasterTheoremToAll(player);
        } else {
            applyMasterTheorem(player, monster);
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(3);
            upgradeMagicNumber(2);
        }
    }
}
