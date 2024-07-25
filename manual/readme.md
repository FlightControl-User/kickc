
## KickC manual editing guidelines

The KickC Manual has been edited using Visual Studio Code and the extension:

Name: Markdown All in One
Id: yzhang.markdown-all-in-one
Description: All you need to write Markdown (keyboard shortcuts, table of contents, auto preview and more)
Version: 3.6.2
Publisher: Yu Zhang
VS Marketplace Link: https://marketplace.visualstudio.com/items?itemName=yzhang.markdown-all-in-one

This extension allows to automatically renumber the headers of the sections and to generate a table of contents.

### Header renumbering of the sections

The header numbering of the sections is done automatically using the function **Markdown All In One: Add/Update Section Numbers**.

The header numbering of the sections can be removed using the function **Markdown All In One: Remove Section Numbers**.



### Table of Contents update

The Table of Contents is also automatically updated/generated, using the function **Markdown All In One: Update Table of Contents**.

Ensure that in File -> Preferences -> Settings and then search for Markdown All in One, the following settings are properly configured:

"markdown.extension.toc.levels": "1..2"
"markdown.extension.toc.orderedList": false

## KickC manual export to pdf

The manual has been exported to PDF using the Visual Studio Code extension:

Name: Markdown PDF
Id: yzane.markdown-pdf
Description: Convert Markdown to PDF
Version: 1.5.0
Publisher: yzane
VS Marketplace Link: https://marketplace.visualstudio.com/items?itemName=yzane.markdown-pdf