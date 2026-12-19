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
import com.megacrit.cardcrawl.helpers.CardLibrary;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import java.util.List;

public class RpPlusPlus extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RpPlusPlus.class.getSimpleName());

    public RpPlusPlus() {
        super(ID, 2, CardType.SKILL, CardRarity.RARE, CardTarget.ALL_ENEMY);
        this.magicNumber = this.baseMagicNumber = 12;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new DrawCardAction(1, new ResolveWrathAction(player, this.magicNumber)));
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

        private ResolveWrathAction(AbstractPlayer player, int multiplier) {
            this.player = player;
            this.amount = multiplier;
        }

        @Override
        public void update() {
            if (this.isDone) { return; }
            this.isDone = true;
            if (DrawCardAction.drawnCards.isEmpty() || this.player == null
                    || this.player.isDead || this.player.isDeadOrEscaped()) {
                return;
            }
            AbstractCard drawn = DrawCardAction.drawnCards.get(0);
            int cost = originalCost(drawn);
            if (cost == 0) { return; }

            List<AbstractMonster> enemies = livingEnemies();
            if (enemies.isEmpty()) { return; }

            int base = (int) Math.min(Integer.MAX_VALUE, (long) cost * this.amount);
            for (int i = enemies.size() - 1; i >= 0; i--) {
                AbstractMonster enemy = enemies.get(i);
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
                info.applyEnemyPowersOnly(enemy);
                addToTop(new DamageAction(enemy, info, AttackEffect.LIGHTNING));
            }
        }

        private static int originalCost(AbstractCard drawn) {
            if (drawn == null || drawn.cost < 0) {
                return 0;
            }
            if (drawn instanceof Magallan) {
                return Magallan.originalCost(drawn.upgraded);
            }
            if (drawn instanceof Muelsyse) {
                return Muelsyse.originalCost(drawn.upgraded);
            }
            AbstractCard prototype = CardLibrary.getCard(drawn.cardID);
            if (prototype != null && !drawn.upgraded) {
                return Math.max(0, prototype.cost);
            }
            AbstractCard fresh = prototype != null ? prototype.makeCopy() : drawn.makeCopy();
            if (fresh == null) {
                return Math.max(0, drawn.cost);
            }
            int upgrades = drawn.timesUpgraded > 0 ? drawn.timesUpgraded : (drawn.upgraded ? 1 : 0);
            for (int i = 0; i < upgrades && fresh.canUpgrade(); i++) {
                fresh.upgrade();
            }
            return Math.max(0, fresh.cost);
        }
    }
}
