#include "../../../main.h"
#include "gui/gui.h"

#include <sstream>

/* ListWidget */

ListWidget::ListWidget()
	: ListBox()
{
	m_itemSize = { 0.0f, UISettings::dialogListItemHeight() };
}

void ListWidget::performLayout()
{
	m_itemSize.x = ImMax(m_itemSize.x, this->minSize().x);
	this->setItemSize(m_itemSize);
	ListBox::performLayout();
}

void ListWidget::assemble(const std::string& data)
{
	std::vector < std::vector<Label*> > vRows;

	/* ������ ������ */
	std::stringstream ss_data(data);
	std::string s_row;
	while (std::getline(ss_data, s_row, '\n'))
	{
		if (s_row.length() == 0) continue;

		std::vector<Label*> vRowItems;

		/* ������ �������� ����� */
		std::stringstream ss_row(s_row);
		std::string s_item;
		while (std::getline(ss_row, s_item, '\t'))
		{
			bool locked = s_item.find("[Locked]") != std::string::npos;
			Label* label = new Label(s_item,
				locked ? ImColor(0.55f, 0.55f, 0.55f) : ImColor(1.0f, 1.0f, 1.0f),
				false, UISettings::fontSize() / 1.9f);
			label->performLayout();
			vRowItems.push_back(label);
		}

		vRows.push_back(vRowItems);
	}

	/* ������������ ����������� ������ ��� ������� ������� */
	std::vector<float> vColumnsWidth;
	for (int r_idx = 0; r_idx < vRows.size(); r_idx++)
	{
		for (int c_idx = 0; c_idx < vRows[r_idx].size(); c_idx++)
		{
			if (vColumnsWidth.size() < (c_idx + 1)) {
				vColumnsWidth.push_back(0.0f);
			}

			vColumnsWidth[c_idx] = std::max(vColumnsWidth[c_idx], vRows[r_idx][c_idx]->width());
		}
	}

	float max_width = 0.0f;
	for (int r_idx = 0; r_idx < vRows.size(); r_idx++)
	{
		ItemWidget* item = new ItemWidget();
		this->addItem(item);

		float pos_x = UISettings::padding();
		for (int c_idx = 0; c_idx < vRows[r_idx].size(); c_idx++)
		{
			Label* l = vRows[r_idx][c_idx];
			item->add(l, pos_x);
			pos_x += vColumnsWidth[c_idx] + UISettings::padding() * 5;
			max_width = std::max(max_width, pos_x);
		}
	}

	m_itemSize.x = max_width;
}

/* ListWidget::ItemWidget */
ListWidget::ItemWidget::ItemWidget()
{

}

void ListWidget::ItemWidget::performLayout()
{
	for (auto item : m_itemsData)
	{
		Label* l = item.label;
		l->setPosition(ImVec2(
			item.pos_x,
			(height() - l->height()) / 2)
		);
	}
}

void ListWidget::ItemWidget::draw(ImGuiRenderer* renderer)
{
	/* card-style row: gold when selected, subtle white otherwise */
	float inset = 4.0f * (height() / 50.0f);
	ImVec2 a = absolutePosition() + ImVec2(0.0f, inset);
	ImVec2 b = absolutePosition() + size() - ImVec2(0.0f, inset);
	if (this->selected())
	{
		renderer->drawRect(a, b, ImColor(0xFF, 0xD5, 0x4A), true, 12.0f);
		for (auto& item : m_itemsData) item.label->setColor(ImColor(20, 20, 20));
	}
	else
	{
		renderer->drawRect(a, b, ImColor(1.0f, 1.0f, 1.0f, 0.07f), true, 12.0f);
		for (auto& item : m_itemsData)
		{
			bool locked = item.label->text().find("[Locked]") != std::string::npos;
			item.label->setColor(locked ? ImColor(0.55f, 0.55f, 0.55f) : ImColor(1.0f, 1.0f, 1.0f));
		}
	}
	ListBoxItem::draw(renderer);
}

void ListWidget::ItemWidget::add(Label* label, float pos_x)
{
	ItemData data;
	data.label = label;
	data.pos_x = pos_x;
	m_itemsData.push_back(data);

	this->addChild(label);
}