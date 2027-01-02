#include "../../../main.h"
#include "gui/gui.h"
#include "../../../game/game.h"
#include "../../../net/netgame.h"

extern CNetGame* pNetGame;

extern void MyLog(const char* fmt, ...);

extern int Button2Show;

/* Dialog */

Dialog::Dialog()
{
	/* title */
	m_title = new DialogTitle();
	this->addChild(m_title);

	m_content = new Content();
	this->addChild(m_content);

	/* button panel */
	m_buttonPanel = new DialogButtonPanel();
	this->addChild(m_buttonPanel);

	m_dialogID = -1;
}

void Dialog::show(int16_t dialog_id, DialogStyle dialog_style, const std::string& title, const std::string& message, const std::string& button1, const std::string& button2)
{
	if (dialog_id >= 0) {
		this->setTitleCaption(title);
		this->setButton1Caption(button1);
		this->setButton2Caption(button2);
		/*if (button2.length() >= 1)
		{
			Button2Show = 1;
		}
		else
		{
			Button2Show = 2;
		}
		if (Button2Show == 2) {
			this->removeChild(button2);
		}
		if (Button2Show == 1) {
			this->addChild(button2);
		}*/
		//MyLog("button2 is %i", button2.length());

		m_content->setActive(dialog_style, message);

		this->performLayout();
		this->setVisible(true);

		m_dialogID = dialog_id;
		//MyLog("Dialog ID %d", dialog_id);
	}
}

void Dialog::hide()
{
	this->setVisible(false);
}

void Dialog::setTitleCaption(const std::string& caption)
{
	m_title->setTitle(caption);
}

void Dialog::setButton1Caption(const std::string& caption)
{
	m_buttonPanel->setButton1Caption(caption);
}

void Dialog::setButton2Caption(const std::string& caption)
{
	m_buttonPanel->setButton2Caption(caption);
}

void Dialog::performLayout()
{
	/* BharatVerse full-screen dialog: cover the whole display */
	ImVec2 screen = parent() ? parent()->size() : maxSize();
	float titleHeight = UISettings::dialogTitleHeight();
	ImVec2 buttonPanelSize = UISettings::dialogButtonPanelSize();
	float padding = UISettings::padding();

	/* content column: wide, but not edge to edge on large screens */
	float columnWidth = screen.x * 0.88f;
	float maxColumnWidth = 560.0f * (screen.y / 480.0f);
	if (columnWidth > maxColumnWidth) columnWidth = maxColumnWidth;
	float contentMaxHeight = screen.y - titleHeight - buttonPanelSize.y - padding * 4.0f;

	m_content->setMinSize(ImVec2(columnWidth, 0.0f));
	m_content->setMaxSize(ImVec2(columnWidth, contentMaxHeight));
	m_content->performLayout();

	this->setSize(screen);
	this->setPosition(ImVec2(0.0f, 0.0f));

	m_title->setSize(ImVec2(screen.x, titleHeight));
	m_title->performLayout();
	m_title->setPosition(ImVec2(0.0f, 0.0f));

	float contentY = titleHeight + padding * 2.0f;
	float freeHeight = contentMaxHeight - m_content->height();
	if (freeHeight > 0.0f) contentY += freeHeight / 2.0f;
	m_content->setPosition(ImVec2((screen.x - m_content->width()) / 2.0f, contentY));

	m_buttonPanel->setFixedSize(buttonPanelSize);
	m_buttonPanel->performLayout();
	m_buttonPanel->setPosition(ImVec2(
		(screen.x - m_buttonPanel->width()) / 2.0f,
		screen.y - m_buttonPanel->height() - padding));
}

void Dialog::draw(ImGuiRenderer* renderer)
{
	renderer->drawRect(absolutePosition(), absolutePosition() + size(), UISettings::dialogBackgroundColor(), true);
	Widget::draw(renderer);
	/* gold accent line under the title */
	float lineY = absolutePosition().y + m_title->height();
	float lineThickness = 3.0f * (size().y / 480.0f);
	renderer->drawRect(ImVec2(absolutePosition().x, lineY),
		ImVec2(absolutePosition().x + size().x, lineY + lineThickness),
		ImColor(0xFF, 0xD5, 0x4A), true);
}

void Dialog::touchEvent(const ImVec2& pos, TouchType type)
{
	if (m_buttonPanel->contains(pos))
	{
		m_buttonPanel->touchEvent(pos, type);
		return;
	}

	Widget::touchEvent(pos, type);
}

/* DialogTitle */
DialogTitle::DialogTitle()
{
	m_label = new Label("Title", ImColor(0xFF, 0xD5, 0x4A), false, UISettings::fontSize() / 1.5f);
	this->addChild(m_label);
}

void DialogTitle::setTitle(const std::string& caption)
{
	m_label->setText(caption);
}

void DialogTitle::performLayout()
{
	m_label->performLayout();
	m_label->setPosition(ImVec2((width() - m_label->width()) / 2.0f, (height() - m_label->height()) / 2.0f));
}

void DialogTitle::draw(ImGuiRenderer* renderer)
{
	renderer->drawRect(absolutePosition(), absolutePosition() + size(), UISettings::dialogTitleBackgroundColor(), true);
	Widget::draw(renderer);
}

/* DialogButtonPanel */
DialogButtonPanel::DialogButtonPanel()
	: Layout(Orientation::HORIZONTAL)
{
	m_button1 = new DialogButton1();
	this->addChild(m_button1);

	m_button2 = new DialogButton2();
	this->addChild(m_button2);
}

void DialogButtonPanel::setButton1Caption(const std::string& caption)
{
	m_button1->setCaption(caption);
}

void DialogButtonPanel::setButton2Caption(const std::string& caption)
{
	m_button2->setCaption(caption);
	m_button2->setVisible(!caption.empty());
}

void DialogButtonPanel::performLayout()
{
	/* center the visible buttons in the panel */
	m_button1->performLayout();
	float totalWidth = m_button1->width();
	if (m_button2->visible())
	{
		m_button2->performLayout();
		totalWidth += UISettings::padding() + m_button2->width();
	}
	float x = (width() - totalWidth) / 2.0f;
	m_button1->setPosition(ImVec2(x, (height() - m_button1->height()) / 2.0f));
	if (m_button2->visible())
	{
		m_button2->setPosition(ImVec2(x + m_button1->width() + UISettings::padding(),
			(height() - m_button2->height()) / 2.0f));
	}
}

/* DialogButtonPanel::DialogButton1 */

DialogButtonPanel::DialogButton1::DialogButton1()
	: Button("", UISettings::fontSize() / 1.8f)
{
	setColor(ImColor(0xFF, 0xD5, 0x4A));
	setColorFocused(ImColor(0xFF, 0xC1, 0x07));
	setCaptionColor(ImColor(20, 20, 20));
}

void DialogButtonPanel::DialogButton1::touchPopEvent()
{
	Dialog* dialog = dynamic_cast<Dialog*>(this->parent()->parent());

	if (pNetGame) {
		pNetGame->SendDialogResponse(dialog->dialogID(), 1, dialog->content()->listItem(), dialog->content()->inputString().c_str());
	}

	dialog->hide();
}

/* DialogButtonPanel::DialogButton2 */

DialogButtonPanel::DialogButton2::DialogButton2()
	: Button("", UISettings::fontSize() / 1.8f)
{
	setColor(ImColor(1.0f, 1.0f, 1.0f, 0.12f));
	setColorFocused(ImColor(1.0f, 1.0f, 1.0f, 0.25f));
}

void DialogButtonPanel::DialogButton2::touchPopEvent()
{
	Dialog* dialog = dynamic_cast<Dialog*>(this->parent()->parent());

	if (pNetGame) {
		pNetGame->SendDialogResponse(dialog->dialogID(), 0, dialog->content()->listItem(), dialog->content()->inputString().c_str());
	}

	dialog->hide();
}