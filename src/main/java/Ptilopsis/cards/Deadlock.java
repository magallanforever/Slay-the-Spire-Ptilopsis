package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.ArtifactPower;
import com.megacrit.cardcrawl.powers.GainStrengthPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;

public class Deadlock extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Deadlock.class.getSimpleName());

    public Deadlock() {
        super(ID, 2, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 12;
        this.magicNumber = this.baseMagicNumber = 2;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_HEAVY);
        addToBot(new ApplyPowerAction(monster, player, new WeakPower(monster, this.magicNumber, false)));
        addToBot(new ApplyPowerAction(monster, player, new VulnerablePower(monster, this.magicNumber, false)));
        int strengthLoss = this.upgraded ? 6 : 4;
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                if (!monster.isDeadOrEscaped() && monster.getIntentBaseDmg() >= 0) {
                    // Weak and Vulnerable have resolved, so only remaining Artifact can block this loss.
                    if (!monster.hasPower(ArtifactPower.POWER_ID)) {
                        addToTop(new ApplyPowerAction(monster, player,
                                new GainStrengthPower(monster, strengthLoss), strengthLoss, true));
                    }
                    addToTop(new ApplyPowerAction(monster, player,
                            new StrengthPower(monster, -strengthLoss)));
                }
                this.isDone = true;
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(4);
            upgradeMagicNumber(1);
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
