package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.CipherChoiceAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class SSHProtocol extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("SSHProtocol");

    public SSHProtocol() {
        super(ID, 2, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 3;
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new CipherChoiceAction(player, this.magicNumber, CipherChoiceAction.Mode.CONSTRUCT));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
            this.exhaust = false;
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
