package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class RpPlusPlus extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RpPlusPlus.class.getSimpleName());

    public RpPlusPlus() {
        super(ID, 2, CardType.SKILL, CardRarity.RARE, CardTarget.ENEMY);
        this.magicNumber = this.baseMagicNumber = 12;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new DrawCardAction(1, new ResolveWrathAction(player, monster, this.magicNumber)));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(4);
            this.name = CardCrawlGame.languagePack.getCardStrings(ID).NAME + "++";
            initializeTitle();
        }
    }

    private static final class ResolveWrathAction extends AbstractGameAction {
        private final AbstractPlayer player;

        private ResolveWrathAction(AbstractPlayer player, AbstractMonster target, int multiplier) {
            this.player = player;
            this.target = target;
            this.amount = multiplier;
        }

        @Override
        public void update() {
            if (this.isDone) { return; }
            this.isDone = true;
            if (DrawCardAction.drawnCards.isEmpty() || this.target == null
                    || this.target.isDead || this.target.isDeadOrEscaped()
                    || this.player.isDead || this.player.isDeadOrEscaped()) {
                return;
            }
            AbstractCard drawn = DrawCardAction.drawnCards.get(0);
            int cost = drawn.costForTurn >= 0 ? drawn.costForTurn : 0;
            if (cost == 0) { return; }

            int base = (int) Math.min(Integer.MAX_VALUE, (long) cost * this.amount);
            DamageInfo info = new DamageInfo(this.player, base, DamageInfo.DamageType.NORMAL) {
                @Override
                public void applyEnemyPowersOnly(AbstractCreature target) {
                    // The 2022 desktop method restarts each hook at base, losing Vulnerable
                    // in the final pass. Carry the result through both target-only passes.
                    float damage = this.base;
                    for (AbstractPower power : target.powers) {
                        damage = power.atDamageReceive(damage, this.type);
                    }
                    for (AbstractPower power : target.powers) {
                        damage = power.atDamageFinalReceive(damage, this.type);
                    }
                    this.output = Math.max(0, (int) damage);
                    this.isModified = this.output != this.base;
                }
            };
            info.applyEnemyPowersOnly(this.target);
            addToTop(new DamageAction(this.target, info, AttackEffect.LIGHTNING));
        }
    }
}
