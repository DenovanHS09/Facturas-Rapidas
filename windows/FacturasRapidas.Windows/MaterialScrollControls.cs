using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;

namespace FacturasRapidas.Windows
{
    internal sealed class MaterialScrollBar : Control
    {
        private int _maximum;
        private int _page = 1;
        private int _value;
        private bool _hovered;
        private bool _dragging;
        private int _dragOffset;
        public Orientation Orientation { get; set; } = Orientation.Vertical;
        public event EventHandler ValueChanged;
        public int Value { get { return _value; } }

        public MaterialScrollBar()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw | ControlStyles.SupportsTransparentBackColor, true);
            BackColor = Color.Transparent;
            Cursor = Cursors.Hand;
            Width = 12;
        }

        public void SetRange(int maximum, int page)
        {
            _maximum = Math.Max(0, maximum);
            _page = Math.Max(1, page);
            _value = Math.Max(0, Math.Min(_maximum, _value));
            Visible = _maximum > 0;
            Invalidate();
        }

        public void SetPosition(int value)
        {
            _value = Math.Max(0, Math.Min(_maximum, value));
            Invalidate();
        }

        private Rectangle ThumbBounds()
        {
            int axisLength = Orientation == Orientation.Vertical ? Height : Width;
            int crossLength = Orientation == Orientation.Vertical ? Width : Height;
            if (_maximum <= 0 || axisLength <= 0) return Rectangle.Empty;
            int total = _maximum + _page;
            int thumbLength = Math.Max(28, (int)Math.Round(axisLength * (_page / (double)total)));
            thumbLength = Math.Min(axisLength, thumbLength);
            int travel = Math.Max(0, axisLength - thumbLength);
            int position = _maximum == 0 ? 0 : (int)Math.Round(travel * (_value / (double)_maximum));
            int thickness = _hovered || _dragging ? 8 : 5;
            if (Orientation == Orientation.Vertical)
                return new Rectangle((crossLength - thickness) / 2, position, thickness, thumbLength);
            return new Rectangle(position, (crossLength - thickness) / 2, thumbLength, thickness);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            if (_maximum <= 0) return;
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            var thumb = ThumbBounds();
            var color = MaterialYouTheme.ScrollbarColor;
            int radius = Math.Min(thumb.Width, thumb.Height);
            using (var brush = new SolidBrush(Color.FromArgb(_dragging ? 230 : _hovered ? 190 : 145, color)))
            using (var path = new GraphicsPath())
            {
                if (Orientation == Orientation.Vertical)
                {
                    path.AddArc(thumb.Left, thumb.Top, radius, radius, 180, 90);
                    path.AddArc(thumb.Right - radius, thumb.Top, radius, radius, 270, 90);
                    path.AddArc(thumb.Right - radius, thumb.Bottom - radius, radius, radius, 0, 90);
                    path.AddArc(thumb.Left, thumb.Bottom - radius, radius, radius, 90, 90);
                }
                else
                {
                    path.AddArc(thumb.Left, thumb.Top, radius, radius, 180, 90);
                    path.AddArc(thumb.Right - radius, thumb.Top, radius, radius, 270, 90);
                    path.AddArc(thumb.Right - radius, thumb.Bottom - radius, radius, radius, 0, 90);
                    path.AddArc(thumb.Left, thumb.Bottom - radius, radius, radius, 90, 90);
                }
                path.CloseFigure();
                e.Graphics.FillPath(brush, path);
            }
        }

        protected override void OnMouseEnter(EventArgs e) { _hovered = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { if (!_dragging) _hovered = false; Invalidate(); base.OnMouseLeave(e); }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            base.OnMouseDown(e);
            if (e.Button != MouseButtons.Left || _maximum <= 0) return;
            var thumb = ThumbBounds();
            int position = Orientation == Orientation.Vertical ? e.Y : e.X;
            int thumbStart = Orientation == Orientation.Vertical ? thumb.Top : thumb.Left;
            int thumbEnd = Orientation == Orientation.Vertical ? thumb.Bottom : thumb.Right;
            if (position >= thumbStart && position <= thumbEnd)
            {
                _dragging = true;
                _dragOffset = position - thumbStart;
            }
            else SetValue(_value + (position < thumbStart ? -_page : _page));
            Capture = true;
            Invalidate();
        }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            base.OnMouseMove(e);
            if (!_dragging || _maximum <= 0) return;
            var thumb = ThumbBounds();
            int axisLength = Orientation == Orientation.Vertical ? Height : Width;
            int thumbLength = Orientation == Orientation.Vertical ? thumb.Height : thumb.Width;
            int travel = Math.Max(1, axisLength - thumbLength);
            int position = Orientation == Orientation.Vertical ? e.Y : e.X;
            int start = Math.Max(0, Math.Min(travel, position - _dragOffset));
            SetValue((int)Math.Round(_maximum * (start / (double)travel)));
        }

        protected override void OnMouseUp(MouseEventArgs e)
        {
            base.OnMouseUp(e);
            _dragging = false;
            Capture = false;
            _hovered = ClientRectangle.Contains(e.Location);
            Invalidate();
        }

        private void SetValue(int value)
        {
            int next = Math.Max(0, Math.Min(_maximum, value));
            if (next == _value) return;
            _value = next;
            Invalidate();
            var handler = ValueChanged;
            if (handler != null) handler(this, EventArgs.Empty);
        }
    }

    internal sealed class MaterialDataGridView : DataGridView
    {
        private readonly MaterialScrollBar _verticalScrollBar;
        private readonly MaterialScrollBar _horizontalScrollBar;
        private bool _syncing;

        public MaterialDataGridView()
        {
            ScrollBars = ScrollBars.None;
            Padding = new Padding(0, 0, 12, 12);
            _verticalScrollBar = new MaterialScrollBar { Dock = DockStyle.Right, Width = 12, Visible = false };
            _horizontalScrollBar = new MaterialScrollBar { Dock = DockStyle.Bottom, Height = 12, Width = 12, Margin = new Padding(0, 0, 12, 0), Orientation = Orientation.Horizontal, Visible = false };
            Controls.Add(_verticalScrollBar);
            Controls.Add(_horizontalScrollBar);
            _verticalScrollBar.BringToFront();
            _horizontalScrollBar.BringToFront();
            _verticalScrollBar.ValueChanged += delegate { ScrollToRow(_verticalScrollBar.Value); };
            _horizontalScrollBar.ValueChanged += delegate { ScrollToColumn(_horizontalScrollBar.Value); };
            DataBindingComplete += delegate { UpdateMaterialScrollBars(); };
            RowsAdded += delegate { UpdateMaterialScrollBars(); };
            RowsRemoved += delegate { UpdateMaterialScrollBars(); };
            ColumnAdded += delegate { UpdateMaterialScrollBars(); };
            ColumnRemoved += delegate { UpdateMaterialScrollBars(); };
            Resize += delegate { UpdateMaterialScrollBars(); };
            Scroll += delegate { UpdateMaterialScrollBars(); };
            Sorted += delegate { UpdateMaterialScrollBars(); };
        }

        private void ScrollToRow(int index)
        {
            if (_syncing || Rows.Count == 0) return;
            try
            {
                int row = Math.Max(0, Math.Min(Rows.Count - 1, index));
                while (row < Rows.Count && !Rows[row].Visible) row++;
                if (row < Rows.Count) FirstDisplayedScrollingRowIndex = row;
            }
            catch { }
        }

        private void ScrollToColumn(int index)
        {
            if (_syncing || Columns.Count == 0) return;
            try
            {
                int column = Math.Max(0, Math.Min(Columns.Count - 1, index));
                while (column < Columns.Count && !Columns[column].Visible) column++;
                if (column < Columns.Count) FirstDisplayedScrollingColumnIndex = column;
            }
            catch { }
        }

        private void UpdateMaterialScrollBars()
        {
            if (_verticalScrollBar == null || _horizontalScrollBar == null || IsDisposed || !IsHandleCreated || _syncing) return;
            try
            {
                _syncing = true;
                int visibleRows = Math.Max(1, DisplayedRowCount(false));
                int totalRows = 0;
                foreach (DataGridViewRow row in Rows) if (row.Visible) totalRows++;
                int maxRows = Math.Max(0, totalRows - visibleRows);
                int currentRow = 0;
                if (FirstDisplayedScrollingRowIndex >= 0)
                    for (int i = 0; i < FirstDisplayedScrollingRowIndex && i < Rows.Count; i++) if (Rows[i].Visible) currentRow++;
                _verticalScrollBar.SetRange(maxRows, visibleRows);
                _verticalScrollBar.SetPosition(currentRow);

                int visibleColumns = Math.Max(1, DisplayedColumnCount(false));
                int totalColumns = 0;
                foreach (DataGridViewColumn column in Columns) if (column.Visible) totalColumns++;
                int maxColumns = Math.Max(0, totalColumns - visibleColumns);
                int currentColumn = 0;
                if (FirstDisplayedScrollingColumnIndex >= 0)
                    for (int i = 0; i < FirstDisplayedScrollingColumnIndex && i < Columns.Count; i++) if (Columns[i].Visible) currentColumn++;
                _horizontalScrollBar.SetRange(maxColumns, visibleColumns);
                _horizontalScrollBar.SetPosition(currentColumn);
                var nextPadding = new Padding(0, 0, _verticalScrollBar.Visible ? 12 : 0, _horizontalScrollBar.Visible ? 12 : 0);
                if (Padding != nextPadding)
                {
                    Padding = nextPadding;
                    BeginInvoke((Action)UpdateMaterialScrollBars);
                }
            }
            catch { }
            finally { _syncing = false; }
        }
    }

    internal sealed class MaterialScrollPanel : Panel
    {
        private readonly Panel _viewport;
        private readonly MaterialScrollBar _scrollBar;
        private bool _layoutPending;
        private bool _updatingLayout;
        public Panel ContentPanel { get; private set; }

        public MaterialScrollPanel()
        {
            AutoScroll = false;
            _viewport = new Panel { Dock = DockStyle.Fill, Margin = new Padding(0), Padding = new Padding(0), BackColor = Color.Transparent };
            ContentPanel = new Panel
            {
                AutoSize = false,
                AutoSizeMode = AutoSizeMode.GrowAndShrink,
                Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right,
                Location = new Point(0, 0),
                Margin = new Padding(0),
                Padding = new Padding(0),
                BackColor = Color.Transparent
            };
            _scrollBar = new MaterialScrollBar
            {
                Width = 12,
                Visible = false,
                Anchor = AnchorStyles.Top | AnchorStyles.Bottom | AnchorStyles.Right
            };
            _viewport.Controls.Add(ContentPanel);
            _viewport.Controls.Add(_scrollBar);
            _scrollBar.BringToFront();
            _scrollBar.ValueChanged += delegate { ContentPanel.Top = -_scrollBar.Value; };
            ContentPanel.ControlAdded += delegate(object sender, ControlEventArgs e)
            {
                AttachWheel(e.Control);
                AttachContentSize(e.Control);
                ScheduleLayout();
            };
            ContentPanel.ControlRemoved += delegate { ScheduleLayout(); };
            _viewport.Resize += delegate { ScheduleLayout(); };
            Controls.Add(_viewport);
            HandleCreated += delegate { ScheduleLayout(); };
            VisibleChanged += delegate { if (Visible) ScheduleLayout(); };
            MouseWheel += HandleMouseWheel;
        }

        public void RefreshContentLayout() { ScheduleLayout(); }

        private void AttachWheel(Control control)
        {
            if (control == null) return;
            control.MouseWheel += HandleMouseWheel;
            control.SizeChanged += delegate { ScheduleLayout(); };
            control.ControlAdded += delegate(object sender, ControlEventArgs e)
            {
                AttachWheel(e.Control);
                ScheduleLayout();
            };
            foreach (Control child in control.Controls) AttachWheel(child);
        }

        private void HandleMouseWheel(object sender, MouseEventArgs e)
        {
            if (_scrollBar.Visible && e.Delta != 0)
            {
                int notches = Math.Max(1, Math.Abs(e.Delta) / 120);
                int next = _scrollBar.Value + (e.Delta > 0 ? -48 : 48) * notches;
                _scrollBar.SetPosition(next);
                ContentPanel.Top = -_scrollBar.Value;
            }
        }

        private void ScheduleLayout()
        {
            if (_layoutPending || _updatingLayout || IsDisposed || !IsHandleCreated) return;
            _layoutPending = true;
            try
            {
                BeginInvoke((Action)delegate
                {
                    _layoutPending = false;
                    if (IsDisposed || !IsHandleCreated) return;
                    UpdateContentLayout();
                });
            }
            catch (InvalidOperationException)
            {
                _layoutPending = false;
            }
        }

        private void UpdateContentLayout()
        {
            if (_updatingLayout || IsDisposed || _viewport.IsDisposed || ContentPanel.IsDisposed) return;
            _updatingLayout = true;
            try
            {
                int viewportWidth = Math.Max(0, _viewport.ClientSize.Width);
                int viewportHeight = Math.Max(0, _viewport.ClientSize.Height);
                int contentWidth = Math.Max(0, viewportWidth - _scrollBar.Width);

                // Reserve the scrollbar lane even while hidden. This prevents a width/height
                // feedback loop when wrapped content crosses the vertical-scroll threshold.
                _scrollBar.Bounds = new Rectangle(contentWidth, 0, _scrollBar.Width, viewportHeight);
                if (ContentPanel.Width != contentWidth) ContentPanel.Width = contentWidth;
                ContentPanel.PerformLayout();
                foreach (Control child in ContentPanel.Controls) child.PerformLayout();

                int contentHeight = 0;
                foreach (Control child in ContentPanel.Controls)
                {
                    if (child.Visible)
                        contentHeight = Math.Max(contentHeight, child.Bottom + child.Margin.Bottom);
                }

                int preferredHeight = ContentPanel.GetPreferredSize(new Size(viewportWidth, 0)).Height;
                contentHeight = Math.Max(contentHeight, preferredHeight);
                contentHeight = Math.Max(viewportHeight, contentHeight);
                if (ContentPanel.Height != contentHeight) ContentPanel.Height = contentHeight;

                int maximum = Math.Max(0, ContentPanel.Height - viewportHeight);
                _scrollBar.SetRange(maximum, Math.Max(1, viewportHeight));
                _scrollBar.SetPosition(Math.Min(_scrollBar.Value, maximum));
                ContentPanel.Top = -_scrollBar.Value;
            }
            finally
            {
                _updatingLayout = false;
            }
        }
    }
}
