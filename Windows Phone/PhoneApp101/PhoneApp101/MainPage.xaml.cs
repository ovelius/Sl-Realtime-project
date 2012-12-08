using System;
using System.Collections.Generic;
using System.Linq;
using System.Net;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Documents;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Shapes;
using Microsoft.Phone.Controls;
using System.IO.IsolatedStorage;
using Microsoft.Phone.Shell;

namespace PhoneApp101
{

    public  class StopItem {

        public StopItem(String name, int id)
        {
            this.name = name;
            this.id = id;
        }
        public string name { get; set; }
        public int id { get; set; }

        public override string ToString()
        {
            return name;
        }
    }

    public partial class Page1 : PhoneApplicationPage
    {
        public Page1()
        {
            InitializeComponent();
            int count = 0;
            if (IsolatedStorageSettings.ApplicationSettings.Contains("count"))
            {
                count = (int)IsolatedStorageSettings.ApplicationSettings["count"];
            }


            for (int c = 1; c < count; c++)
            {
                if (IsolatedStorageSettings.ApplicationSettings.Contains("ok" + c))
                {
                    ShellTile TileToFind = ShellTile.ActiveTiles.FirstOrDefault(x => x.NavigationUri.ToString().Contains("id=" + c));
                    if (TileToFind != null)
                    {
                        String stop = IsolatedStorageSettings.ApplicationSettings["name" + c] as String;
                        this.tileList.Items.Add(new StopItem(stop,c));
                    }
                    else
                    {
                        removeConfig(c);
                    }
                }
            }

            int tid = count - 1;
            if (!IsolatedStorageSettings.ApplicationSettings.Contains("ok" + tid))
            {
                removeConfig(tid);                
            }
        }

        public readonly String[] KEYS = {"sid","name","subway","useBack", "subindex","dep","subname"};


        private void removeConfig(int id)
        {
            foreach (String k in KEYS)
            {
                IsolatedStorageSettings.ApplicationSettings.Remove(k + id);
            }
            IsolatedStorageSettings.ApplicationSettings.Save();
        }


        private void Button_Click(object sender, RoutedEventArgs e)
        {
            NavigationService.Navigate(new Uri("/AddStopPan.xaml", UriKind.Relative));
        }

        private void tileList_SelectionChanged(object sender, SelectionChangedEventArgs e)
        {
            if (e.AddedItems.Count > 0)
            {
                StopItem s = e.AddedItems[0] as StopItem;
                NavigationService.Navigate(new Uri("/AddStopPan.xaml?id="+s.id, UriKind.Relative));
            }
        }
    }
}