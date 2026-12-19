package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.ClockSyncPower;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.FocusPower;

public class ClockSync extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(ClockSync.class.getSimpleName());

    public ClockSync() {
        super(ID, 1, CardType.POWER, CardRarity.UNCOMMON, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 2;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new ApplyPowerAction(player, player, new FocusPower(player, this.magicNumber), this.magicNumber));
        int stacks = this.upgraded ? 2 : 1;
        addToBot(new ApplyPowerAction(player, player, new ClockSyncPower(player, stacks), stacks));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
