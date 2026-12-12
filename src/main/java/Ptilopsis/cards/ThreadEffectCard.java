package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.CipherGrowthPower;
import Ptilopsis.powers.AsymmetricEncryptionPower;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.unique.DoubleYourBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;

/** Temporary effect cards are not registered in the reward or generation pools. */
public final class ThreadEffectCard extends AbstractPtilopsisCard {
    public enum Effect {
        GUARD("CacheBarrier"), DRAW("WakeSignal"), RECOVER("EnergyRecovery"), PULSE("MedicalPulse"),
        CALCIFICATION("CalcificationGuard"), DOUBLE_BLOCK("CalcificationRelease"),
        THEOREM("GradientStep"), THEOREM_ALL("GradientRelease"),
        ENEMY_GUARD("OverloadGuard"), OVERLOAD_DISCARD("OverloadDiscard"), OVERLOAD_DRAW("OverloadDraw"),
        ENCRYPTION("Encryption"), DECRYPTION("Decryption"),
        SCORCHED_EARTH("ScorchedEarth"), SCORCHED_EARTH_RELEASE("ScorchedEarthRelease"), MEEBO_EXPLOSION("MeeboExplosion");

        private final String id;

        Effect(String id) {
            this.id = id;
        }

        public String getDisplayName() {
            return CardCrawlGame.languagePack.getCardStrings(Ptilopsis.makeID(this.id)).NAME;
        }

        private boolean dealsAreaDamage() {
            return this == PULSE || this == SCORCHED_EARTH || this == SCORCHED_EARTH_RELEASE || this == MEEBO_EXPLOSION;
        }
    }

    private final Effect effect;
    private final boolean cipherThread;
    private static final int CIPHER_UPGRADE_BONUS = 3;

    public ThreadEffectCard(Effect effect, int amount) {
        this(effect, amount, false);
    }

    private ThreadEffectCard(Effect effect, int amount, boolean cipherThread) {
        super(Ptilopsis.makeID(effect.id), 0,
                effect.dealsAreaDamage() || effect == Effect.ENCRYPTION ? CardType.ATTACK : CardType.SKILL, CardRarity.SPECIAL,
                targetFor(effect));
        this.effect = effect;
        this.cipherThread = cipherThread;
        this.baseBlock = this.block = effect == Effect.GUARD || effect == Effect.CALCIFICATION
                || effect == Effect.ENEMY_GUARD || effect == Effect.DECRYPTION ? amount : 0;
        this.baseMagicNumber = this.magicNumber = amount;
        this.baseDamage = this.damage = effect.dealsAreaDamage() || effect == Effect.ENCRYPTION ? amount : 0;
        this.isMultiDamage = effect.dealsAreaDamage();
        this.purgeOnUse = true;
        if (effect == Effect.CALCIFICATION && amount == 5) {
            upgradeName();
        }
    }

    public static ThreadEffectCard cipherThread(Kind kind, boolean upgraded) {
        ThreadEffectCard card = new ThreadEffectCard(
                kind == Kind.ENCRYPTION ? Effect.ENCRYPTION : Effect.DECRYPTION, 1, true);
        if (upgraded) { card.upgrade(); }
        card.refreshCipherBase();
        return card;
    }

    private static CardTarget targetFor(Effect effect) {
        if (effect == Effect.THEOREM || effect == Effect.ENCRYPTION) {
            return CardTarget.ENEMY;
        }
        if (effect.dealsAreaDamage() || effect == Effect.THEOREM_ALL) {
            return CardTarget.ALL_ENEMY;
        }
        return CardTarget.SELF;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        if (this.effect == Effect.ENCRYPTION || this.effect == Effect.DECRYPTION) {
            // Read growth at execution, not when queued: earlier tokens may have increased it.
            if (this.effect == Effect.ENCRYPTION) {
                if (monster == null || monster.isDeadOrEscaped() || monster.halfDead) { return; }
                calculateCardDamage(monster);
                dealDamage(player, monster, AbstractGameAction.AttackEffect.LIGHTNING);
            } else {
                applyPowers();
                gainBlock(player);
            }
            addToBot(new ApplyPowerAction(player, player, new CipherGrowthPower(player, cipherKind(), 1), 1));
        } else if (this.effect.dealsAreaDamage()) {
            dealDamageToAll(player, AbstractGameAction.AttackEffect.FIRE);
            if (this.effect == Effect.SCORCHED_EARTH_RELEASE) {
                applyPowerToSurvivingEnemies(player, enemy -> new VulnerablePower(enemy, 2, false));
            } else if (this.effect == Effect.MEEBO_EXPLOSION) {
                applyPowerToSurvivingEnemies(player, enemy -> new WeakPower(enemy, 1, false));
            }
        } else if (this.effect == Effect.THEOREM) {
            applyMasterTheorem(player, monster);
        } else if (this.effect == Effect.THEOREM_ALL) {
            applyMasterTheoremToAll(player);
        } else if (this.effect == Effect.DOUBLE_BLOCK) {
            addToBot(new DoubleYourBlockAction(player));
        } else if (this.effect == Effect.ENEMY_GUARD) {
            for (AbstractMonster enemy : AbstractDungeon.getMonsters().monsters) {
                if (!enemy.isDeadOrEscaped() && !enemy.halfDead && enemy.currentHealth > 0) {
                    gainBlock(player);
                }
            }
        } else if (this.effect == Effect.OVERLOAD_DISCARD) {
            addToBot(new com.megacrit.cardcrawl.actions.common.DiscardAction(player, player, 1, true));
        } else if (this.effect == Effect.GUARD || this.effect == Effect.CALCIFICATION) {
            gainBlock(player);
        } else {
            if (this.effect == Effect.RECOVER) {
                gainEnergy(1);
            }
            drawCards(player);
        }
    }

    private Kind cipherKind() {
        return this.effect == Effect.ENCRYPTION ? Kind.ENCRYPTION : Kind.DECRYPTION;
    }

    private void refreshCipherBase() {
        if (this.cipherThread && AsymmetricEncryptionPower.isActive(AbstractDungeon.player)) {
            upgrade();
        }
        int bonus = this.upgraded ? CIPHER_UPGRADE_BONUS : 0;
        if (this.effect == Effect.ENCRYPTION) {
            this.baseDamage = CipherGrowthPower.baseValue(AbstractDungeon.player, Kind.ENCRYPTION) + bonus;
        } else if (this.effect == Effect.DECRYPTION) {
            this.baseBlock = CipherGrowthPower.baseValue(AbstractDungeon.player, Kind.DECRYPTION) + bonus;
        }
    }

    @Override
    public void applyPowers() {
        refreshCipherBase();
        super.applyPowers();
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        refreshCipherBase();
        super.calculateCardDamage(monster);
    }

    @Override
    public void upgrade() {
        if (this.cipherThread && !this.upgraded) {
            upgradeName();
        }
    }

    @Override
    public AbstractCard makeCopy() {
        ThreadEffectCard copy = new ThreadEffectCard(this.effect, this.baseMagicNumber, this.cipherThread);
        if (this.cipherThread && this.upgraded) { copy.upgrade(); }
        return copy;
    }
}
