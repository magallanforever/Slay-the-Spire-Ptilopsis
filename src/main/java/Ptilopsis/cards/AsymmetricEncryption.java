package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.AsymmetricEncryptionPower;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class AsymmetricEncryption extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("AsymmetricEncryption");

    public AsymmetricEncryption() {
        super(ID, 2, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new ApplyPowerAction(player, player, new AsymmetricEncryptionPower(player), 1));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(1);
        }
    }
}
