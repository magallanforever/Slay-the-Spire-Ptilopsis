package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ApplyMasterTheoremAction;
import Ptilopsis.actions.ThreadCommandAction;
import Ptilopsis.character.PtilopsisCharacter;
import Ptilopsis.threads.ThreadNetwork;
import Ptilopsis.threads.ThreadFunction;
import basemod.abstracts.CustomCard;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.CardStrings;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public abstract class AbstractPtilopsisCard extends CustomCard {
    private static final String DEFAULT_CARD_IMAGE = Ptilopsis.resourcePath("img/cards/default.png");

    protected AbstractPtilopsisCard(String id, int cost, CardType type, CardRarity rarity, CardTarget target) {
        super(
                id,
                getCardStrings(id).NAME,
                resolveCardImage(id),
                cost,
                getCardStrings(id).DESCRIPTION,
                type,
                PtilopsisCharacter.Enums.PTILOPSIS_COLOR,
                rarity,
                target
        );
    }

    private static String resolveCardImage(String id) {
        String prefix = Ptilopsis.MOD_ID + ":";
        String shortId = id.startsWith(prefix) ? id.substring(prefix.length()) : id;
        String candidate = Ptilopsis.resourcePath("img/cards/" + shortId + ".png");
        return AbstractPtilopsisCard.class.getResource("/" + candidate) != null ? candidate : DEFAULT_CARD_IMAGE;
    }

    protected void dealDamage(AbstractPlayer player, AbstractMonster monster, AbstractGameAction.AttackEffect effect) {
        dealDamage(player, monster, this.damage, effect);
    }

    protected void dealDamage(AbstractPlayer player, AbstractMonster monster, int amount, AbstractGameAction.AttackEffect effect) {
        addToBot(new DamageAction(monster, new DamageInfo(player, amount, this.damageTypeForTurn), effect));
    }

    protected void dealDamageToAll(AbstractPlayer player, AbstractGameAction.AttackEffect effect) {
        addToBot(new DamageAllEnemiesAction(player, this.multiDamage, this.damageTypeForTurn, effect));
    }

    protected void applyPowerToSurvivingEnemies(AbstractPlayer player, Function<AbstractMonster, AbstractPower> createPower) {
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                List<AbstractMonster> enemies = livingEnemies();
                for (int i = enemies.size() - 1; i >= 0; i--) {
                    AbstractMonster enemy = enemies.get(i);
                    AbstractPower power = createPower.apply(enemy);
                    addToTop(new ApplyPowerAction(enemy, player, power, power.amount));
                }
                this.isDone = true;
            }
        });
    }

    protected void gainBlock(AbstractPlayer player) {
        addToBot(new GainBlockAction(player, player, this.block));
    }

    protected void applyMasterTheorem(AbstractPlayer player, AbstractMonster monster) {
        if (monster != null && !monster.isDeadOrEscaped()) {
            addToBot(new ApplyMasterTheoremAction(player, monster, this.magicNumber));
        }
    }

    protected void applyMasterTheoremToAll(AbstractPlayer player) {
        for (AbstractMonster enemy : AbstractDungeon.getMonsters().monsters) {
            applyMasterTheorem(player, enemy);
        }
    }

    protected static List<AbstractMonster> livingEnemies() {
        if (!CombatCardCounter.isCombatActive() || AbstractDungeon.getMonsters() == null) {
            return Collections.emptyList();
        }
        List<AbstractMonster> living = new ArrayList<>();
        for (AbstractMonster enemy : AbstractDungeon.getMonsters().monsters) {
            if (!enemy.isDead && !enemy.isDeadOrEscaped() && !enemy.halfDead && enemy.currentHealth > 0) {
                living.add(enemy);
            }
        }
        return living;
    }

    protected void drawCards(AbstractPlayer player) {
        drawCards(player, this.magicNumber);
    }

    protected void drawCards(AbstractPlayer player, int amount) {
        if (amount > 0) {
            addToBot(new DrawCardAction(player, amount));
        }
    }

    protected void createEmptyMutableThread(AbstractPlayer player) {
        addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.CREATE_EMPTY_MUTABLE));
    }

    protected void installReadOnlyThread(AbstractPlayer player, ThreadFunction function) {
        addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.INSTALL_READ_ONLY, function));
    }

    protected void triggerAllDestructEffects(AbstractPlayer player) {
        addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.TRIGGER_ALL_DESTRUCT_EFFECTS));
    }

    protected int activeThreadCount(AbstractPlayer player) {
        return ThreadNetwork.activeThreadCount(player);
    }

    protected void gainEnergy(int amount) {
        addToBot(new GainEnergyAction(amount));
    }

    private static CardStrings getCardStrings(String id) {
        return CardCrawlGame.languagePack.getCardStrings(id);
    }
}
