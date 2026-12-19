package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.WeakPower;

public class SignalJam extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(SignalJam.class.getSimpleName());

    public SignalJam() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.ALL_ENEMY);
        this.block = this.baseBlock = 3;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        gainBlock(player);
        int weak = this.magicNumber;
        applyPowerToSurvivingEnemies(player, enemy -> new WeakPower(enemy, weak, false));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBlock(2);
            upgradeMagicNumber(1);
        }
    }
}
