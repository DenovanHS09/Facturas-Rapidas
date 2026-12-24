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

        public event EventHandler ValueChanged;
        public int Value { get { return _value; } }

        public MaterialScrollBar()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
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

        private Rectangle ThumbBounds()
        {
            if (_maximum <= 0 || Height <= 0) return Rectangle.Empty;
            int total = _maximum + _page;
            int thumbHeight = Math.Max(28, (int)Math.Round(Height * (_page / (double)total)));
            thumbHeight = Math.Min(Height, thumbHeight);
            int travel = Math.Max(0, Height - thumbHeight);
            int top = _maximum == 0 ? 0 : (int)Math.Round(travel * (_value / (double)_maximum));
            int width = _hovered || _dragging ? 8 : 5;
            return new Rectangle((Width - width) / 2, top, width, thumbHeight);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            if (_maximum <= 0) return;
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            var thumb = ThumbBounds();
            var color = MaterialYouTheme.ScrollbarColor;
            using (var brush = new SolidBrush(Color.FromArgb(_dragging ? 230 : _hovered ? 190 : 145, color)))
            using (var path = new GraphicsPath())
            {
                path.AddArc(thumb.Left, thumb.Top, thumb.Width, thumb.Width, 180, 90);
                path.AddArc(thumb.Right - thumb.Width, thumb.Top, thumb.Width, thumb.Width, 270, 90);
                path.AddArc(thumb.Right - thumb.Width, thumb.Bottom - thumb.Width, thumb.Width, thumb.Width, 0, 90);
                path.AddArc(thumb.Left, thumb.Bottom - thumb.Width, thumb.Width, thumb.Width, 90, 90);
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
            if (thumb.Contains(e.Location))
            {
                _dragging = true;
                _dragOffset = e.Y - thumb.Top;
            }
            else
            {
                SetValue(_value + (e.Y < thumb.Top ? -_page : _page));
            }
            Capture = true;
            Invalidate();
        }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            base.OnMouseMove(e);
            if (!_dragging || _maximum <= 0) return;
            var thumb = ThumbBounds();
            int thumbHeight = thumb.Height;
            int travel = Math.Max(1, Height - thumbHeight);
            int top = Math.Max(0, Math.Min(travel, e.Y - _dragOffset));
            SetValue((int)Math.Round(_maximum * (top / (double)travel)));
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
        private bool _syncing;

        public MaterialDataGridView()
        {
            ScrollBars = ScrollBars.None;
            Padding = new Padding(0, 0, 12, 0);
            _verticalScrollBar = new MaterialScrollBar { Dock = DockStyle.Right, Width = 12, Visible = false };
            Controls.Add(_verticalScrollBar);
            _verticalScrollBar.BringToFront();
            _verticalScrollBar.ValueChanged += delegate { ScrollToRow(_verticalScrollBar.Value); };
            DataBindingComplete += delegate { UpdateMaterialScrollBar(); };
            RowsAdded += delegate { UpdateMaterialScrollBar(); };
            RowsRemoved += delegate { UpdateMaterialScrollBar(); };
            Resize += delegate { UpdateMaterialScrollBar(); };
            Scroll += delegate { UpdateMaterialScrollBar(); };
            Sorted += delegate { UpdateMaterialScrollBar(); };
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

        private void UpdateMaterialScrollBar()
        {
            if (_verticalScrollBar == null || IsDisposed || !IsHandleCreated) return;
            try
            {
                _syncing = true;
                int visible = Math.Max(1, DisplayedRowCount(false));
                int total = 0;
                foreach (DataGridViewRow row in Rows) if (row.Visible) total++;
                int maximum = Math.Max(0, total - visible);
                int current = 0;
                if (FirstDisplayedScrollingRowIndex >= 0)
                {
                    for (int i = 0; i < FirstDisplayedScrollingRowIndex && i < Rows.Count; i++)
                        if (Rows[i].Visible) current++;
                }
                _verticalScrollBar.SetRange(maximum, visible);
                if (maximum > 0 && current != _verticalScrollBar.Value)
                {
                    // Reuse the public range setter while keeping grid scroll events as the source of truth.
                    _verticalScrollBar.SetRange(maximum, visible);
                }
            }
            catch { }
            finally { _syncing = false; }
        }
    }
}
