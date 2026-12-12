package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.StaticPulseAction;
import Ptilopsis.powers.StaticPulsePower;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class StaticPulse extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("StaticPulse");

    public StaticPulse() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new ApplyPowerAction(player, player, new StaticPulsePower(player), 1));
        addToBot(new StaticPulseAction(player));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.exhaust = false;
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
