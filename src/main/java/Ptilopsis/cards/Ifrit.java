package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.effects.ScorchedEarthThreadEffect;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;

public class Ifrit extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Ifrit.class.getSimpleName());

    public Ifrit() {
        super(ID, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
        this.isMultiDamage = true;
        this.damage = this.baseDamage = 12;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamageToAll(player, AbstractGameAction.AttackEffect.FIRE);
        applyPowerToSurvivingEnemies(player, enemy -> new VulnerablePower(enemy, 2, false));
        installReadOnlyThread(player, new ScorchedEarthThreadEffect(this.upgraded));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(4);
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
