package com.golems.entity;

import com.golems.config.GolemsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.village.Merchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * A golem that trades. Right-click it and you get the ordinary villager trading screen.
 *
 * <p>It implements {@link Merchant} directly rather than extending {@code MerchantEntity},
 * because {@code MerchantEntity} descends from {@code PassiveEntity} and this needs to stay
 * a golem. The cost is that the plumbing below — customer tracking, opening the screen,
 * restocking — is spelled out here instead of inherited.
 */
public class EmeraldGolemEntity extends AbstractGolemEntity implements Merchant {

	/**
	 * The pool a golem draws its offers from. Skewed towards building materials and
	 * saplings, on the theory that anyone talking to a golem is probably building more
	 * golems.
	 */
	private static final List<Supplier<TradeOffer>> TRADE_POOL = List.of(
			// Buying from the player.
			() -> new TradeOffer(new TradedItem(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 2, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.COAL, 15), new ItemStack(Items.EMERALD), 16, 2, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.GOLD_NUGGET, 24), new ItemStack(Items.EMERALD), 12, 2, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.OAK_LOG, 24), new ItemStack(Items.EMERALD), 12, 2, 0.05F),
			// Selling to the player.
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 3), new ItemStack(Items.IRON_INGOT, 2), 12, 3, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 1), new ItemStack(Items.OAK_SAPLING, 4), 16, 1, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 1), new ItemStack(Items.POPPY, 6), 16, 1, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 5), new ItemStack(Items.GOLD_INGOT, 3), 8, 4, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 12), new ItemStack(Items.OBSIDIAN, 4), 6, 5, 0.05F),
			() -> new TradeOffer(new TradedItem(Items.EMERALD, 8), new ItemStack(Items.CARVED_PUMPKIN, 2), 8, 3, 0.05F)
	);

	@Nullable
	private PlayerEntity customer;
	@Nullable
	private TradeOfferList offers;
	private int restockTimer;

	public EmeraldGolemEntity(EntityType<? extends EmeraldGolemEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return createGolemAttributes()
				.add(EntityAttributes.MAX_HEALTH, 50.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 5.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.26);
	}

	@Override
	public Item getRepairItem() {
		return Items.EMERALD;
	}

	// --- Trading -------------------------------------------------------------------

	private void buildOffers() {
		List<Supplier<TradeOffer>> pool = new ArrayList<>(TRADE_POOL);
		Collections.shuffle(pool, new java.util.Random(this.random.nextLong()));

		int count = Math.clamp(GolemsConfig.get().emeraldGolemTradeCount, 1, pool.size());
		TradeOfferList built = new TradeOfferList();
		for (int i = 0; i < count; i++) {
			built.add(pool.get(i).get());
		}
		this.offers = built;
	}

	@Override
	public TradeOfferList getOffers() {
		if (this.offers == null) {
			this.buildOffers();
		}
		return this.offers;
	}

	@Override
	public void setCustomer(@Nullable PlayerEntity customer) {
		this.customer = customer;
	}

	@Nullable
	@Override
	public PlayerEntity getCustomer() {
		return this.customer;
	}

	@Override
	public void setOffersFromServer(TradeOfferList offers) {
		this.offers = offers;
	}

	@Override
	public void trade(TradeOffer offer) {
		offer.use();
		this.playSound(this.getYesSound(), 1.0F, 1.0F);
	}

	@Override
	public void onSellingItem(ItemStack stack) {
		if (!this.getWorld().isClient() && !stack.isEmpty()) {
			this.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, 1.0F);
		}
	}

	@Override
	public World getMerchantWorld() {
		return this.getWorld();
	}

	@Override
	public int getExperience() {
		return 0;
	}

	@Override
	public void setExperienceFromServer(int experience) {
		// Not a levelling merchant; nothing to track.
	}

	@Override
	public boolean isLeveledMerchant() {
		return false;
	}

	@Override
	public boolean canRefreshTrades() {
		return false;
	}

	@Override
	public SoundEvent getYesSound() {
		return SoundEvents.ENTITY_VILLAGER_YES;
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		// Let the base class handle repairs first, so emeralds heal a hurt golem
		// instead of silently opening the shop.
		if (stack.isOf(this.getRepairItem()) && this.getHealth() < this.getMaxHealth()) {
			return super.interactMob(player, hand);
		}

		if (this.isAlive() && !this.hasCustomer()) {
			// Both sides return SUCCESS so the client plays the arm swing; only the
			// server actually opens the screen.
			if (!this.getWorld().isClient()) {
				this.setCustomer(player);
				this.openTradeScreen(player);
			}
			return ActionResult.SUCCESS;
		}
		return ActionResult.PASS;
	}

	private boolean hasCustomer() {
		return this.customer != null;
	}

	private void openTradeScreen(PlayerEntity player) {
		OptionalInt syncId = player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
				(id, playerInventory, p) -> new MerchantScreenHandler(id, playerInventory, this),
				this.getDisplayName()));

		if (syncId.isPresent()) {
			TradeOfferList current = this.getOffers();
			if (!current.isEmpty()) {
				player.sendTradeOffers(syncId.getAsInt(), current, 1, this.getExperience(),
						this.isLeveledMerchant(), this.canRefreshTrades());
			}
		}
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		if (this.getWorld().isClient()) {
			return;
		}

		// Stand still while someone is shopping, and let go of the customer as soon as
		// they close the screen or wander off.
		if (this.hasCustomer()) {
			if (this.customer.isRemoved() || !(this.customer.currentScreenHandler instanceof MerchantScreenHandler)) {
				this.setCustomer(null);
			} else {
				this.getNavigation().stop();
				this.getLookControl().lookAt(this.customer, 30.0F, 30.0F);
			}
		}

		if (--this.restockTimer <= 0) {
			this.restockTimer = Math.max(1, GolemsConfig.get().emeraldGolemRestockInterval);
			if (this.offers != null) {
				this.offers.forEach(TradeOffer::resetUses);
			}
		}
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putInt("RestockTimer", this.restockTimer);
		if (this.offers != null) {
			view.put("Offers", TradeOfferList.CODEC, this.offers);
		}
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		this.restockTimer = view.getInt("RestockTimer", 0);
		view.read("Offers", TradeOfferList.CODEC).ifPresent(read -> this.offers = read);
	}
}
