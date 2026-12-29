package io.github.steaf23.ancientwarfare.client.core.manual;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The manual, an open book with two pages. It gets smaller where it does not fit. */
public class ManualScreen extends Screen {
	private static final Identifier BOOK = AncientWarfare.id("textures/gui/manual.png");
	private static final String CONTENTS = "table_of_contents";
	private static final int TEXTURE_SIZE = 512;
	private static final int BOOK_WIDTH = 412;
	private static final int BOOK_HEIGHT = 254;
	private static final int MARGIN = 16;
	private static final int FOOTER = 14;
	private static final int LINE = 9;
	private static final int GAP = 5;
	private static final int ITEM = 18;
	private static final int HEADING_ROOM = 5 * LINE;
	private static final int INK = 0xff3f2f1f;
	private static final int HEADING_INK = 0xff7a1f10;
	private static final int LINK_INK = 0xff1f3f8f;

	/** Where to go back to. */
	private record Place(String chapter, int page) {
	}

	/** Something on a page that is not split. */
	private record Piece(int height, @Nullable FormattedCharSequence text, int color, ManualContent.@Nullable Image image, List<ItemStack> items, ManualContent.@Nullable Link link) {
	}

	private final Deque<Place> history = new ArrayDeque<>();
	private final List<List<Piece>> pages = new ArrayList<>();
	private String chapter = CONTENTS;
	private int page;
	private int left;
	private int top;
	private int bookWidth;
	private int bookHeight;
	private Button back;
	private Button previous;
	private Button next;

	public ManualScreen() {
		super(Component.translatable(AWItems.MANUAL.getDescriptionId()));
	}

	@Override
	protected void init() {
		bookWidth = Math.min(BOOK_WIDTH, width - 8);
		bookHeight = Math.min(BOOK_HEIGHT, height - 8);
		left = (width - bookWidth) / 2;
		top = (height - bookHeight) / 2;
		int buttons = top + bookHeight - MARGIN - FOOTER + 2;
		previous = addRenderableWidget(new PageButton(left + MARGIN, buttons, false, _ -> turn(-1), true));
		next = addRenderableWidget(new PageButton(left + bookWidth - MARGIN - 23, buttons, true, _ -> turn(1), true));
		back = addRenderableWidget(Button.builder(Component.literal("<"), _ -> goBack()).bounds(left + MARGIN + 28, buttons - 1, 16, 14).build());
		layOut();
	}

	/** Opens a chapter, and remembers where the reader was. */
	public void open(String chapter, int page) {
		history.push(new Place(this.chapter, this.page));
		show(new Place(chapter, page));
	}

	private void goBack() {
		if (!history.isEmpty()) {
			show(history.pop());
		}
	}

	private void show(Place place) {
		chapter = place.chapter;
		page = place.page;
		layOut();
	}

	/** Turns that many times two pages. */
	public void turn(int times) {
		page += times * 2;
		update();
	}

	private void update() {
		page = Math.clamp(page, 0, Math.max(0, pages.size() - 1)) / 2 * 2;
		previous.visible = page > 0;
		next.visible = page + 2 < pages.size();
		back.visible = !history.isEmpty();
	}

	private int pageWidth() {
		return bookWidth / 2 - MARGIN - 8;
	}

	private int pageHeight() {
		return bookHeight - 2 * MARGIN - FOOTER;
	}

	private void layOut() {
		pages.clear();
		pages.add(new ArrayList<>());
		for (ManualContent.Element element : ManualContent.load(minecraft.getResourceManager(), minecraft.getLanguageManager().getSelected(), chapter).elements()) {
			if (element.level() > 0) {
				if (room() < HEADING_ROOM) {
					pages.add(new ArrayList<>());
				}
				lines(Component.literal(element.text()).withStyle(element.level() == 1 ? ChatFormatting.BOLD : ChatFormatting.UNDERLINE), HEADING_INK, null);
				gap();
			} else if (element.image() != null) {
				ManualContent.Image image = element.image();
				int height = Math.min(pageHeight(), pageWidth() * image.height() / image.width());
				add(new Piece(height, null, 0, image, List.of(), null));
				gap();
			} else if (!element.items().isEmpty()) {
				int perRow = pageWidth() / ITEM;
				for (int i = 0; i < element.items().size(); i += perRow) {
					add(new Piece(ITEM, null, 0, null, element.items().subList(i, Math.min(element.items().size(), i + perRow)), null));
				}
				gap();
			} else if (!element.links().isEmpty()) {
				for (ManualContent.Link link : element.links()) {
					lines(Component.literal(link.text()), LINK_INK, link);
					gap();
				}
			} else {
				for (String paragraph : element.text().split("\n")) {
					lines(Component.literal(paragraph), INK, null);
					gap();
				}
			}
		}
		update();
	}

	private void lines(Component text, int color, ManualContent.@Nullable Link link) {
		for (FormattedCharSequence line : font.split(text, pageWidth())) {
			add(new Piece(LINE, line, color, null, List.of(), link));
		}
	}

	private int room() {
		return pageHeight() - pages.getLast().stream().mapToInt(Piece::height).sum();
	}

	private void add(Piece piece) {
		if (room() < piece.height && !pages.getLast().isEmpty()) {
			pages.add(new ArrayList<>());
		}
		pages.getLast().add(piece);
	}

	/** No page begins with a gap. */
	private void gap() {
		if (!pages.getLast().isEmpty() && room() >= GAP) {
			add(new Piece(GAP, null, 0, null, List.of(), null));
		}
	}

	private int pageLeft(int side) {
		return side == 0 ? left + MARGIN : left + bookWidth / 2 + 8;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK, left, top, 0, 0, bookWidth, bookHeight, BOOK_WIDTH, BOOK_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		for (int side = 0; side < 2 && page + side < pages.size(); side++) {
			int x = pageLeft(side);
			int y = top + MARGIN;
			for (Piece piece : pages.get(page + side)) {
				extractPiece(graphics, piece, x, y, mouseX, mouseY);
				y += piece.height;
			}
			String number = String.valueOf(page + side + 1);
			graphics.text(font, number, x + (pageWidth() - font.width(number)) / 2, top + bookHeight - MARGIN - FOOTER + 6, INK, false);
		}
	}

	private void extractPiece(GuiGraphicsExtractor graphics, Piece piece, int x, int y, int mouseX, int mouseY) {
		if (piece.text != null) {
			boolean hovered = piece.link != null && isInside(mouseX, mouseY, x, y, pageWidth(), piece.height);
			graphics.text(font, piece.text, x, y, hovered ? HEADING_INK : piece.color, false);
		} else if (piece.image != null) {
			ManualContent.Image image = piece.image;
			int width = Math.min(pageWidth(), piece.height * image.width() / image.height());
			graphics.blit(RenderPipelines.GUI_TEXTURED, image.texture(), x + (pageWidth() - width) / 2, y, 0, 0, width, piece.height, image.width(), image.height(), image.width(), image.height());
		}
		int itemX = x + (pageWidth() - piece.items.size() * ITEM) / 2;
		for (ItemStack stack : piece.items) {
			graphics.item(stack, itemX + 1, y + 1);
			if (isInside(mouseX, mouseY, itemX, y, ITEM, ITEM)) {
				graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
			}
			itemX += ITEM;
		}
	}

	private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		for (int side = 0; side < 2 && page + side < pages.size(); side++) {
			int y = top + MARGIN;
			for (Piece piece : pages.get(page + side)) {
				if (piece.link != null && isInside(event.x(), event.y(), pageLeft(side), y, pageWidth(), piece.height)) {
					open(piece.link.chapter(), 0);
					return true;
				}
				y += piece.height;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollY != 0) {
			turn(scrollY > 0 ? -1 : 1);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
